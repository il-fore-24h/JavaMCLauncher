package it.mclauncher.download;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.*;
import it.mclauncher.config.Config;
import it.mclauncher.util.RelaySupport;

public final class DownloadManager {
    @FunctionalInterface public interface ProgressListener { void onProgress(long downloaded, long total, Path target); }
    private static final ProgressListener NOOP = (downloaded, total, target) -> {};
    private final HttpClient http;
    private final ProgressListener listener;
    public DownloadManager() { this(null, NOOP); }
    public DownloadManager(Config config) { this(config, NOOP); }
    public DownloadManager(Config config, ProgressListener listener) {
        this.http = RelaySupport.configureHttpClient(HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL), config).build();
        this.listener = listener == null ? NOOP : listener;
    }

    public Path download(URI source, Path target, String expectedSha1) throws IOException, InterruptedException {
        Files.createDirectories(target.toAbsolutePath().getParent());
        Path temporary = target.resolveSibling(target.getFileName() + ".part");
        HttpResponse<InputStream> response = http.send(HttpRequest.newBuilder(source).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() / 100 != 2) {
            response.body().close(); Files.deleteIfExists(temporary);
            throw new IOException("Download HTTP " + response.statusCode() + ": " + source);
        }
        long total = response.headers().firstValueAsLong("Content-Length").orElse(-1L), downloaded = 0;
        try (InputStream input = response.body(); OutputStream output = Files.newOutputStream(temporary)) {
            byte[] buffer = new byte[64 * 1024]; int read;
            listener.onProgress(0, total, target);
            while ((read = input.read(buffer)) != -1) {
                if (read == 0) continue;
                output.write(buffer, 0, read); downloaded += read; listener.onProgress(downloaded, total, target);
            }
        }
        if (expectedSha1 != null && !expectedSha1.isBlank()) {
            String actual = sha1(temporary);
            if (!expectedSha1.equalsIgnoreCase(actual)) { Files.deleteIfExists(temporary); throw new IOException("SHA-1 non valido per " + source); }
        }
        Path result = Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        listener.onProgress(total > 0 ? total : downloaded, total > 0 ? total : downloaded, target);
        return result;
    }

    private static String sha1(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            try (var input = Files.newInputStream(file)) { byte[] buffer = new byte[8192]; int read; while ((read = input.read(buffer)) >= 0) if (read > 0) digest.update(buffer, 0, read); }
            var result = new StringBuilder(); for (byte value : digest.digest()) result.append("%02x".formatted(value)); return result.toString();
        } catch (NoSuchAlgorithmException e) { throw new IOException("SHA-1 non disponibile", e); }
    }
}
