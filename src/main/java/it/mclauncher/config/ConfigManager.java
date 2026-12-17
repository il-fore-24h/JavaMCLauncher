package it.mclauncher.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.*;

public final class ConfigManager {
    private final Path file;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private Config config;
    public ConfigManager(Path base) { this.file = base.resolve("launcher.json"); }
    public Config load() throws IOException {
        if (Files.exists(file)) config = mapper.readValue(file.toFile(), Config.class); else { config = new Config(); save(); }
        return config;
    }
    public void save() throws IOException { Files.createDirectories(file.getParent()); mapper.writeValue(file.toFile(), config); }
    public Config get() { return config; }
    public Path getFile() { return file; }
}
