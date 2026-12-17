package it.mclauncher.download;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.*;
import it.mclauncher.config.Config;
import it.mclauncher.util.RelaySupport;

public final class DownloadManager {
    private final HttpClient http;
    public DownloadManager() { this(null); }
    public DownloadManager(Config config) { this.http = RelaySupport.configureHttpClient(HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL), config).build(); }

    public Path download(URI source, Path target, String expectedSha1) throws IOException, InterruptedException {
        Files.createDirectories(target.toAbsolutePath().getParent());
        Path temporary = target.resolveSibling(target.getFileName() + ".part");
        var response = http.send(HttpRequest.newBuilder(source).GET().build(), HttpResponse.BodyHandlers.ofFile(temporary));
        if (response.statusCode() / 100 != 2) {
            Files.deleteIfExists(temporary);
            throw new IOException("Download HTTP " + response.statusCode() + ": " + source);
        }
        if (expectedSha1 != null && !expectedSha1.isBlank()) {
            String actual = sha1(temporary);
            if (!expectedSha1.equalsIgnoreCase(actual)) {
                Files.deleteIfExists(temporary);
                throw new IOException("SHA-1 non valido per " + source);
            }
        }
        return Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String sha1(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            try (var input = Files.newInputStream(file)) {
                byte[] buffer = new byte[8192]; int read;
                while ((read = input.read(buffer)) >= 0) if (read > 0) digest.update(buffer, 0, read);
            }
            var result = new StringBuilder();
            for (byte value : digest.digest()) result.append("%02x".formatted(value));
            return result.toString();
        } catch (NoSuchAlgorithmException e) { throw new IOException("SHA-1 non disponibile", e); }
    }
}
