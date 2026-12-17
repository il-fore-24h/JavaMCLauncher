package it.mclauncher.launcher;

import java.io.IOException;
import java.nio.file.*;
import java.util.zip.*;

public final class NativeExtractor {
    private NativeExtractor() {}
    public static void extract(Path archive, Path destination) throws IOException {
        Files.createDirectories(destination);
        Path normalizedRoot = destination.toAbsolutePath().normalize();
        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                Path output = normalizedRoot.resolve(entry.getName()).normalize();
                if (!output.startsWith(normalizedRoot)) throw new IOException("Entry ZIP non sicura: " + entry.getName());
                if (entry.isDirectory()) Files.createDirectories(output); else {
                    Files.createDirectories(output.getParent());
                    Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
