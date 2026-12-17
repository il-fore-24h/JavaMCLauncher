package it.mclauncher.util;

import it.mclauncher.config.Config;
import java.io.*;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Relay integration. HTTPS mode exposes a local SOCKS5 port and tunnels each TCP stream in WebSocket binary frames. */
public final class RelaySupport {
    private RelaySupport() {}
    private static final Map<String, LocalBridge> BRIDGES = new ConcurrentHashMap<>();

    public static HttpClient.Builder configureHttpClient(HttpClient.Builder builder, Config config) {
        if (config == null || !config.relayEnabled) return builder;
        int port = localPort(config);
        return builder.proxy(ProxySelector.of(new InetSocketAddress("127.0.0.1", port)));
    }

    public static List<String> jvmOptions(Config config) {
        if (config == null || !config.relayEnabled) return List.of();
        int port = localPort(config);
        return List.of("-DsocksProxyHost=127.0.0.1", "-DsocksProxyPort=" + port, "-DsocksProxyVersion=5");
    }

    public static void validate(Config config) {
        if (config == null) throw new IllegalArgumentException("Configurazione relay mancante");
        if ("HTTPS".equalsIgnoreCase(config.relayMode)) {
            if (config.relayUrl == null || config.relayUrl.isBlank()) throw new IllegalArgumentException("URL HTTPS relay obbligatorio");
            URI uri = URI.create(config.relayUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) && !"wss".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("L'URL relay deve iniziare con https://");
            if (config.relayLocalPort < 0 || config.relayLocalPort > 65535) throw new IllegalArgumentException("Porta locale relay non valida");
        } else {
            if (config.relayHost == null || config.relayHost.isBlank()) throw new IllegalArgumentException("Host relay obbligatorio");
            if (config.relayPort < 1 || config.relayPort > 65535) throw new IllegalArgumentException("Porta relay non valida");
        }
    }

    public static int localPort(Config config) {
        validate(config);
        if (!"HTTPS".equalsIgnoreCase(config.relayMode)) return config.relayPort;
        String key = config.relayUrl + ":" + config.relayLocalPort + ":" + config.relayToken;
        LocalBridge bridge = BRIDGES.computeIfAbsent(key, ignored -> new LocalBridge(config.relayUrl, config.relayLocalPort, config.relayToken));
        bridge.start();
        return bridge.port();
    }

    public static void testConnection(Config config, Duration timeout) throws IOException {
        int port = localPort(config);
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), (int) timeout.toMillis());
            socket.setSoTimeout((int) timeout.toMillis());
            OutputStream out = socket.getOutputStream();
            out.write(new byte[] {0x05, 0x01, 0x00}); out.flush();
            byte[] response = socket.getInputStream().readNBytes(2);
            if (response.length != 2 || response[0] != 0x05 || response[1] != 0x00) throw new IOException("Il relay non accetta SOCKS5 senza autenticazione");
        }
    }

    private static final class LocalBridge {
        private final String url;
        private final String token;
        private final int requestedPort;
        private volatile ServerSocket server;
        private ExecutorService workers;
        LocalBridge(String url, int requestedPort, String token) { this.url = url; this.requestedPort = requestedPort; this.token = token == null ? "" : token; }
        synchronized void start() {
            if (server != null) return;
            try {
                server = new ServerSocket(requestedPort, 50, InetAddress.getLoopbackAddress());
                workers = Executors.newCachedThreadPool(r -> { Thread t = new Thread(r, "relay-https-bridge"); t.setDaemon(true); return t; });
                Thread acceptor = new Thread(() -> { while (!server.isClosed()) try { Socket accepted = server.accept(); workers.submit(() -> handle(accepted)); } catch (Exception ignored) {} }, "relay-https-accept");
                acceptor.setDaemon(true); acceptor.start();
            } catch (IOException e) { throw new IllegalStateException("Impossibile avviare bridge relay locale", e); }
        }
        int port() { return server == null ? requestedPort : server.getLocalPort(); }
        private void handle(Socket socket) {
            try (socket) {
                socket.setSoTimeout(30000);
                InputStream in = socket.getInputStream(); OutputStream out = socket.getOutputStream();
                if (in.read() != 5 || in.read() != 1 || in.read() != 0) return;
                out.write(new byte[] {5, 0}); out.flush();
                int version = in.read(), command = in.read(), reserved = in.read(), atyp = in.read();
                if (version != 5 || command != 1) return;
                String host;
                if (atyp == 1) host = InetAddress.getByAddress(in.readNBytes(4)).getHostAddress();
                else if (atyp == 3) host = new String(in.readNBytes(in.read()), java.nio.charset.StandardCharsets.UTF_8);
                else if (atyp == 4) host = InetAddress.getByAddress(in.readNBytes(16)).getHostAddress();
                else return;
                int port = (in.read() << 8) | in.read();
                WsTunnel tunnel = new WsTunnel(url, token);
                try {
                    tunnel.connect(host, port);
                } catch (Exception error) {
                    out.write(new byte[] {5, 1, 0, 1, 0, 0, 0, 0, 0, 0}); out.flush();
                    throw new IOException("Relay HTTPS non raggiungibile: " + rootMessage(error), error);
                }
                out.write(new byte[] {5, 0, 0, 1, 0, 0, 0, 0, 0, 0}); out.flush();
                ExecutorService io = Executors.newFixedThreadPool(2);
                Future<?> upstream = io.submit(() -> { try { byte[] buf = new byte[65536]; int n; while ((n = in.read(buf)) >= 0) tunnel.send(Arrays.copyOf(buf, n)); } catch (Exception ignored) { } finally { tunnel.close(); } });
                try { while (true) { byte[] data = tunnel.receive(); if (data == null || data.length == 0) break; out.write(data); out.flush(); } } finally { upstream.cancel(true); io.shutdownNow(); tunnel.close(); }
            } catch (Exception error) { System.err.println("Relay bridge: " + rootMessage(error)); }
        }
        private static String rootMessage(Throwable error) { Throwable current = error; while (current.getCause() != null && (current.getMessage() == null || current.getMessage().isBlank())) current = current.getCause(); return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage(); }
    }

    private static final class WsTunnel implements WebSocket.Listener {
        private final String endpoint;
        private final String token;
        private final BlockingQueue<byte[]> incoming = new LinkedBlockingQueue<>();
        private final CompletableFuture<String> greeting = new CompletableFuture<>();
        private final AtomicBoolean closed = new AtomicBoolean();
        private volatile WebSocket socket;
        WsTunnel(String endpoint, String token) { this.endpoint = endpoint; this.token = token == null ? "" : token; }
        void connect(String host, int port) throws Exception {
            URI uri = URI.create(endpoint.replaceFirst("^https://", "wss://").replaceFirst("/$", "") + "/tunnel");
            WebSocket.Builder builder = HttpClient.newHttpClient().newWebSocketBuilder().connectTimeout(Duration.ofSeconds(15));
            if (!token.isBlank()) builder.header("X-Github-Token", token);
            socket = builder.buildAsync(uri, this).join();
            socket.sendText("CONNECT " + host + " " + port, true).join();
            greeting.get(20, TimeUnit.SECONDS);
        }
        void send(byte[] data) { if (data.length > 0) socket.sendBinary(ByteBuffer.wrap(data), true); }
        byte[] receive() throws InterruptedException { return incoming.take(); }
        void close() { if (closed.compareAndSet(false, true)) { if (socket != null) socket.sendClose(WebSocket.NORMAL_CLOSURE, "done"); incoming.offer(nullSafeEnd()); } }
        private byte[] nullSafeEnd() { return new byte[0]; }
        public void onOpen(WebSocket ws) { ws.request(1); }
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) { if (data.toString().startsWith("OK")) greeting.complete(data.toString()); else if (data.toString().startsWith("ERROR")) greeting.completeExceptionally(new IOException(data.toString())); ws.request(1); return null; }
        public CompletionStage<?> onBinary(WebSocket ws, ByteBuffer data, boolean last) { byte[] b = new byte[data.remaining()]; data.get(b); incoming.offer(b); ws.request(1); return null; }
        public CompletionStage<?> onClose(WebSocket ws, int status, String reason) { closed.set(true); incoming.offer(new byte[0]); return null; }
        public void onError(WebSocket ws, Throwable error) { greeting.completeExceptionally(error); incoming.offer(new byte[0]); }
    }
}
