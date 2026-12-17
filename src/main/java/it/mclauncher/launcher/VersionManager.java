package it.mclauncher.launcher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.mclauncher.download.DownloadManager;
import it.mclauncher.config.Config;
import it.mclauncher.util.RelaySupport;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;

public final class VersionManager {
    public static final URI MANIFEST = URI.create("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();
    private final DownloadManager downloads;
    public VersionManager() { this(null); }
    public VersionManager(Config config) { this(config, null); }
    public VersionManager(Config config, DownloadManager.ProgressListener progress) { this.http = RelaySupport.configureHttpClient(HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL), config).build(); this.downloads = new DownloadManager(config, progress); }

    public List<JsonNode> fetchVersions() throws IOException, InterruptedException {
        var response = http.send(HttpRequest.newBuilder(MANIFEST).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) throw new IOException("Manifest HTTP " + response.statusCode());
        List<JsonNode> versions = new ArrayList<>();
        for (JsonNode version : mapper.readTree(response.body()).path("versions")) versions.add(version);
        return versions;
    }

    public InstallResult install(JsonNode version, Path minecraftDir) throws IOException, InterruptedException {
        String id = version.path("id").asText(); String metadataUrl = version.path("url").asText();
        if (id.isBlank() || metadataUrl.isBlank()) throw new IOException("Metadati versione incompleti");
        var metadataResponse = http.send(HttpRequest.newBuilder(URI.create(metadataUrl)).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (metadataResponse.statusCode() / 100 != 2) throw new IOException("Version metadata HTTP " + metadataResponse.statusCode());
        JsonNode metadata = mapper.readTree(metadataResponse.body());
        Path versionDir = minecraftDir.resolve("versions").resolve(id); Files.createDirectories(versionDir);
        mapper.writerWithDefaultPrettyPrinter().writeValue(versionDir.resolve(id + ".json").toFile(), metadata);

        JsonNode client = metadata.path("downloads").path("client");
        Path clientJar = versionDir.resolve(id + ".jar");
        downloads.download(URI.create(client.path("url").asText()), clientJar, client.path("sha1").asText());

        int libraries = downloadLibraries(metadata.path("libraries"), minecraftDir.resolve("libraries"));
        int assets = downloadAssets(metadata, minecraftDir.resolve("assets"));
        return new InstallResult(id, clientJar, libraries, assets);
    }

    public Path installClient(JsonNode version, Path minecraftDir) throws IOException, InterruptedException {
        return install(version, minecraftDir).clientJar();
    }

    private int downloadLibraries(JsonNode libraries, Path destination) throws IOException, InterruptedException {
        int count = 0;
        for (JsonNode library : libraries) {
            JsonNode artifact = library.path("downloads").path("artifact");
            if (artifact.path("url").asText().isBlank()) continue;
            Path target = destination.resolve(artifact.path("path").asText());
            downloads.download(URI.create(artifact.path("url").asText()), target, artifact.path("sha1").asText()); count++;
            var classifiers = library.path("downloads").path("classifiers");
            var fields = classifiers.fields();
            while (fields.hasNext()) {
                JsonNode classifier = fields.next().getValue();
                if (classifier.path("url").asText().isBlank()) continue;
                downloads.download(URI.create(classifier.path("url").asText()), destination.resolve(classifier.path("path").asText()), classifier.path("sha1").asText()); count++;
            }
        }
        return count;
    }

    private int downloadAssets(JsonNode metadata, Path destination) throws IOException, InterruptedException {
        JsonNode assetIndex = metadata.path("assetIndex");
        if (assetIndex.path("url").asText().isBlank()) return 0;
        Path indexes = destination.resolve("indexes"); Files.createDirectories(indexes);
        Path indexFile = indexes.resolve(assetIndex.path("id").asText() + ".json");
        downloads.download(URI.create(assetIndex.path("url").asText()), indexFile, assetIndex.path("sha1").asText());
        JsonNode objects = mapper.readTree(indexFile.toFile()).path("objects"); int count = 0;
        for (JsonNode object : objects) {
            String hash = object.path("hash").asText(); if (hash.length() < 2) continue;
            Path target = destination.resolve("objects").resolve(hash.substring(0, 2)).resolve(hash);
            downloads.download(URI.create("https://resources.download.minecraft.net/" + hash.substring(0, 2) + "/" + hash), target, hash); count++;
        }
        return count;
    }

    public record InstallResult(String version, Path clientJar, int libraries, int assets) {}
}
