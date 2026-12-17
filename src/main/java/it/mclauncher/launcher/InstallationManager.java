package it.mclauncher.launcher;

import it.mclauncher.config.Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class InstallationManager {
    private final Path root;
    private final ObjectMapper mapper = new ObjectMapper();
    public InstallationManager(Path root) { this.root = root; }
    public Path root() { return root; }
    public List<String> installedVersions() throws IOException {
        Path versions = root.resolve("versions"); if (!Files.exists(versions)) return List.of();
        try (var stream = Files.list(versions)) {
            return stream.filter(Files::isDirectory).map(p -> p.getFileName().toString()).sorted().toList();
        }
    }
    public Process launch(String version, Config config) throws IOException {
        Path metadataFile = root.resolve("versions").resolve(version).resolve(version + ".json");
        Path jar = root.resolve("versions").resolve(version).resolve(version + ".jar");
        if (!Files.isRegularFile(jar) || !Files.isRegularFile(metadataFile)) throw new IOException("Installazione incompleta: " + version);
        var metadata = mapper.readTree(metadataFile.toFile());
        Path gameDirectory = root.resolve("instances").resolve(version); Files.createDirectories(gameDirectory);
        var profile = new InstallationProfile(version, version, version, gameDirectory.toString(), config.memory, config.javaPath, "vanilla");
        List<String> command = MinecraftLaunchCommand.build(metadata, profile, root, MinecraftLaunchCommand.Session.offline(config.username), config);
        return new ProcessBuilder(command).directory(gameDirectory.toFile()).inheritIO().start();
    }
}
