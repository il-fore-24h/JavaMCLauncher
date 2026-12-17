package it.mclauncher.launcher;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import it.mclauncher.config.Config;
import it.mclauncher.util.RelaySupport;

public final class MinecraftLaunchCommand {
    public record Session(String username, String uuid, String accessToken, String userType) {
        public static Session offline(String username) {
            String safeName = username == null || username.isBlank() ? "Player" : username.trim();
            UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + safeName).getBytes(StandardCharsets.UTF_8));
            return new Session(safeName, uuid.toString(), "0", "legacy");
        }
    }
    private MinecraftLaunchCommand() {}

    public static List<String> build(JsonNode metadata, InstallationProfile profile, Path root, Session session) throws IOException {
        return build(metadata, profile, root, session, null);
    }
    public static List<String> build(JsonNode metadata, InstallationProfile profile, Path root, Session session, Config config) throws IOException {
        String version = metadata.path("id").asText(profile.minecraftVersion); String mainClass = metadata.path("mainClass").asText();
        if (mainClass.isBlank()) throw new IOException("mainClass mancante nei metadata di " + version);
        if (session == null) session = Session.offline("Player");
        Path versionDir = root.resolve("versions").resolve(version); Path natives = versionDir.resolve("natives");
        List<Path> libraries = new ArrayList<>();
        for (JsonNode library : metadata.path("libraries")) {
            if (!allowed(library.path("rules"))) continue;
            JsonNode artifact = library.path("downloads").path("artifact");
            if (!artifact.path("path").asText().isBlank()) libraries.add(root.resolve("libraries").resolve(artifact.path("path").asText()));
        }
        Path client = versionDir.resolve(version + ".jar"); libraries.add(client);
        String classpath = libraries.stream().filter(Files::isRegularFile).map(Path::toString).reduce((a,b) -> a + System.getProperty("path.separator") + b).orElse(client.toString());
        String java = profile.javaPath == null || profile.javaPath.isBlank() ? "java" : profile.javaPath;
        List<String> command = new ArrayList<>(List.of(java)); command.addAll(RelaySupport.jvmOptions(config)); command.addAll(List.of("-Xmx" + profile.memory + "M", "-Djava.library.path=" + natives, "-cp", classpath, mainClass));
        appendArguments(command, metadata.path("arguments").path("jvm"), root, version, profile, session, natives, classpath);
        appendArguments(command, metadata.path("arguments").path("game"), root, version, profile, session, natives, classpath);
        if (!metadata.has("arguments")) command.addAll(List.of("--username", session.username(), "--uuid", session.uuid(), "--accessToken", session.accessToken(), "--userType", session.userType()));
        return command;
    }
    private static void appendArguments(List<String> command, JsonNode arguments, Path root, String version, InstallationProfile profile, Session session, Path natives, String classpath) {
        for (JsonNode argument : arguments) {
            if (argument.isTextual()) command.add(resolve(argument.asText(), root, version, profile, session, natives, classpath));
            else if (argument.isObject() && allowed(argument.path("rules"))) { JsonNode value = argument.path("value"); if (value.isArray()) for (JsonNode item : value) command.add(resolve(item.asText(), root, version, profile, session, natives, classpath)); else if (value.isTextual()) command.add(resolve(value.asText(), root, version, profile, session, natives, classpath)); }
        }
    }
    private static String resolve(String value, Path root, String version, InstallationProfile profile, Session session, Path natives, String classpath) {
        String assetsIndex = version;
        return value.replace("${auth_player_name}", session.username()).replace("${auth_uuid}", session.uuid()).replace("${auth_access_token}", session.accessToken()).replace("${user_type}", session.userType()).replace("${version_name}", version).replace("${game_directory}", profile.gameDirectory).replace("${assets_root}", root.resolve("assets").toString()).replace("${assets_index_name}", assetsIndex).replace("${library_directory}", root.resolve("libraries").toString()).replace("${classpath}", classpath).replace("${natives_directory}", natives.toString()).replace("${version_type}", "release");
    }
    private static boolean allowed(JsonNode rules) { if (!rules.isArray() || rules.isEmpty()) return true; boolean enabled = false; for (JsonNode rule : rules) { String os = rule.path("os").path("name").asText(); if (!os.isBlank() && !os.equals(currentOs())) continue; enabled = "allow".equals(rule.path("action").asText()); } return enabled; }
    private static String currentOs() { String name = System.getProperty("os.name").toLowerCase(Locale.ROOT); return name.contains("win") ? "windows" : name.contains("mac") ? "osx" : "linux"; }
}
