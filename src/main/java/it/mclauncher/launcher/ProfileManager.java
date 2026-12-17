package it.mclauncher.launcher;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class ProfileManager {
    private final Path file;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final Map<String, InstallationProfile> profiles = new LinkedHashMap<>();

    public ProfileManager(Path minecraftRoot) {
        this.file = minecraftRoot.resolve("instances").resolve("profiles.json");
    }
    public void load() throws IOException {
        profiles.clear();
        if (Files.exists(file)) profiles.putAll(mapper.readValue(file.toFile(), new TypeReference<>() {}));
        if (profiles.isEmpty()) profiles.put("default", new InstallationProfile("default", "Default", "", file.getParent().getParent().toString(), 4096, "", "vanilla"));
        save();
    }
    public List<InstallationProfile> list() { return List.copyOf(profiles.values()); }
    public Optional<InstallationProfile> find(String id) { return Optional.ofNullable(profiles.get(id)); }
    public void save() throws IOException { Files.createDirectories(file.getParent()); mapper.writeValue(file.toFile(), profiles); }
    public void upsert(InstallationProfile profile) throws IOException {
        validateId(profile.id); if (profile.name == null || profile.name.isBlank()) throw new IllegalArgumentException("Nome profilo obbligatorio");
        profiles.put(profile.id, profile); save();
    }
    public InstallationProfile duplicate(String sourceId, String newId, String newName) throws IOException {
        InstallationProfile source = profiles.get(sourceId); if (source == null) throw new IllegalArgumentException("Profilo inesistente: " + sourceId);
        validateId(newId); if (profiles.containsKey(newId)) throw new IllegalArgumentException("Profilo già esistente: " + newId);
        InstallationProfile copy = source.copy(newId, newName); profiles.put(newId, copy); save(); return copy;
    }
    public void delete(String id) throws IOException {
        if ("default".equals(id)) throw new IllegalArgumentException("Il profilo default non può essere eliminato");
        if (profiles.remove(id) == null) throw new IllegalArgumentException("Profilo inesistente: " + id); save();
    }
    private static void validateId(String id) { if (id == null || !id.matches("[a-zA-Z0-9._-]{1,48}")) throw new IllegalArgumentException("ID profilo non valido"); }
}
