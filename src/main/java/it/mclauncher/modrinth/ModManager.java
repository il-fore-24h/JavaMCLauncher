package it.mclauncher.modrinth;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.*;
import it.mclauncher.download.DownloadManager;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.*;

public final class ModManager {
    private final ModrinthClient client;
    private final DownloadManager downloads = new DownloadManager();
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final Path modsDirectory;
    private final Path catalogFile;
    private final Map<String, InstalledMod> installed = new LinkedHashMap<>();

    public ModManager(Path profileDirectory, ModrinthClient client) { this.client = client; modsDirectory = profileDirectory.resolve("mods"); catalogFile = modsDirectory.resolve("installed.json"); }
    public void load() throws IOException { installed.clear(); if (Files.exists(catalogFile)) installed.putAll(mapper.readValue(catalogFile.toFile(), new TypeReference<>() {})); }
    public List<InstalledMod> list() { return List.copyOf(installed.values()); }
    public InstalledMod install(String projectId, String minecraftVersion, String loader) throws IOException, InterruptedException {
        var version = client.versions(projectId, minecraftVersion, loader).stream().findFirst().orElseThrow(() -> new IOException("Nessuna versione compatibile verificata"));
        JsonNode file = version.path("files").get(0);
        for (JsonNode candidate : version.path("files")) if (candidate.path("primary").asBoolean(false)) { file = candidate; break; }
        String url = file.path("url").asText(); String name = file.path("filename").asText();
        if (url.isBlank() || name.isBlank() || name.contains("/") || name.contains("\\") || name.contains("..")) throw new IOException("File mod non valido");
        Files.createDirectories(modsDirectory); downloads.download(URI.create(url), modsDirectory.resolve(name), file.path("hashes").path("sha1").asText());
        var result = new InstalledMod(projectId, version.path("id").asText(), name, version.path("name").asText(), minecraftVersion, loader);
        installed.put(projectId, result); save(); return result;
    }
    public void remove(String projectId) throws IOException {
        InstalledMod mod = installed.remove(projectId); if (mod == null) return;
        Files.deleteIfExists(modsDirectory.resolve(mod.fileName)); save();
    }
    private void save() throws IOException { Files.createDirectories(catalogFile.getParent()); mapper.writeValue(catalogFile.toFile(), installed); }
}
