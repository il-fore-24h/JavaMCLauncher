package it.mclauncher.launcher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

public final class VersionManager {
    public static final URI MANIFEST = URI.create("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
    private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
    private final ObjectMapper mapper = new ObjectMapper();
    public List<JsonNode> fetchVersions() throws IOException, InterruptedException {
        var response = http.send(HttpRequest.newBuilder(MANIFEST).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) throw new IOException("Manifest HTTP " + response.statusCode());
        List<JsonNode> versions = new ArrayList<>(); response.body();
        for (JsonNode v : mapper.readTree(response.body()).path("versions")) versions.add(v);
        return versions;
    }
    public Path installClient(JsonNode version, Path minecraftDir) throws IOException, InterruptedException, NoSuchAlgorithmException {
        String id = version.path("id").asText(); String metaUrl = version.path("url").asText();
        if (id.isBlank() || metaUrl.isBlank()) throw new IOException("Metadati versione incompleti");
        var metaResponse = http.send(HttpRequest.newBuilder(URI.create(metaUrl)).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (metaResponse.statusCode() / 100 != 2) throw new IOException("Version metadata HTTP " + metaResponse.statusCode());
        JsonNode meta = mapper.readTree(metaResponse.body()); JsonNode client = meta.path("downloads").path("client");
        Path target = minecraftDir.resolve("versions").resolve(id).resolve(id + ".jar"); Files.createDirectories(target.getParent());
        var bytes = http.send(HttpRequest.newBuilder(URI.create(client.path("url").asText())).GET().build(), HttpResponse.BodyHandlers.ofByteArray()).body();
        String expected = client.path("sha1").asText(); String actual = hex(MessageDigest.getInstance("SHA-1").digest(bytes));
        if (!expected.isBlank() && !expected.equalsIgnoreCase(actual)) throw new IOException("Verifica SHA-1 fallita");
        Files.write(target, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING); return target;
    }
    private static String hex(byte[] bytes) { var sb = new StringBuilder(); for (byte b : bytes) sb.append("%02x".formatted(b)); return sb.toString(); }
}
