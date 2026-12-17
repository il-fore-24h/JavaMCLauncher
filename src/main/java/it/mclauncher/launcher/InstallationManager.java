package it.mclauncher.launcher;

import it.mclauncher.config.Config;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class InstallationManager {
    private final Path root;
    public InstallationManager(Path root) { this.root = root; }
    public Path root() { return root; }
    public List<String> installedVersions() throws IOException {
        Path versions = root.resolve("versions"); if (!Files.exists(versions)) return List.of();
        try (var stream = Files.list(versions)) {
            return stream.filter(Files::isDirectory).map(p -> p.getFileName().toString()).sorted().toList();
        }
    }
    public Process launch(String version, Config config) throws IOException {
        Path jar = root.resolve("versions").resolve(version).resolve(version + ".jar");
        if (!Files.isRegularFile(jar)) throw new IOException("Client non installato: " + version);
        String java = config.javaPath == null || config.javaPath.isBlank() ? "java" : config.javaPath;
        List<String> command = new ArrayList<>(List.of(java, "-Xmx" + config.memory + "M", "-jar", jar.toString(), "--username", config.username));
        return new ProcessBuilder(command).directory(root.toFile()).inheritIO().start();
    }
}
