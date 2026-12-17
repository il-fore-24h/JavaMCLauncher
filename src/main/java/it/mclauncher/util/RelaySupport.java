package it.mclauncher.util;

import it.mclauncher.config.Config;
import java.net.*;
import java.net.http.HttpClient;
import java.util.*;
import java.time.Duration;

public final class RelaySupport {
    private RelaySupport() {}
    public static HttpClient.Builder configureHttpClient(HttpClient.Builder builder, Config config) {
        if (config == null || !config.relayEnabled) return builder;
        validate(config);
        return builder.proxy(ProxySelector.of(new InetSocketAddress(config.relayHost, config.relayPort)));
    }
    public static List<String> jvmOptions(Config config) {
        if (config == null || !config.relayEnabled) return List.of();
        validate(config);
        return List.of("-DsocksProxyHost=" + config.relayHost, "-DsocksProxyPort=" + config.relayPort, "-DsocksProxyVersion=5");
    }
    public static void validate(Config config) {
        if (config.relayHost == null || config.relayHost.isBlank()) throw new IllegalArgumentException("Host relay obbligatorio");
        if (config.relayPort < 1 || config.relayPort > 65535) throw new IllegalArgumentException("Porta relay non valida");
    }
    public static void testConnection(Config config, Duration timeout) throws java.io.IOException {
        validate(config);
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(config.relayHost, config.relayPort), (int) timeout.toMillis());
            socket.setSoTimeout((int) timeout.toMillis());
            socket.getOutputStream().write(new byte[] {0x05, 0x01, 0x00});
            socket.getOutputStream().flush();
            byte[] response = socket.getInputStream().readNBytes(2);
            if (response.length != 2 || response[0] != 0x05 || response[1] != 0x00) throw new java.io.IOException("Il relay non accetta SOCKS5 senza autenticazione");
        }
    }
}
