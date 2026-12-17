package it.mclauncher.java;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class JavaManager {
    public record Runtime(String executable, String version) {}
    public List<Runtime> detect() {
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        candidates.add(System.getProperty("java.home") + "/bin/java");
        String path = System.getenv("PATH");
        if (path != null) for (String dir : path.split(java.io.File.pathSeparator)) candidates.add(Path.of(dir, "java").toString());
        List<Runtime> result = new ArrayList<>();
        for (String candidate : candidates) {
            Path p = Path.of(candidate); if (!Files.isExecutable(p)) continue;
            try { var process = new ProcessBuilder(candidate, "-version").redirectErrorStream(true).start(); String out = new String(process.getInputStream().readAllBytes()); process.waitFor(); result.add(new Runtime(candidate, out.lines().findFirst().orElse("Java runtime"))); }
            catch (IOException | InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }
        return result;
    }
    public boolean isCompatible(String minecraftVersion, Runtime runtime) {
        if (runtime == null) return false;
        return minecraftVersion == null || !minecraftVersion.startsWith("1.20.5") || runtime.version.contains("21");
    }
}
