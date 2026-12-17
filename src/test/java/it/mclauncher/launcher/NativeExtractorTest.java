package it.mclauncher.launcher;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.zip.*;
import static org.junit.jupiter.api.Assertions.*;

class NativeExtractorTest {
    @Test void rejectsZipPathTraversal() throws Exception {
        Path zip = Files.createTempFile("native", ".zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry("../escape.txt")); out.write("bad".getBytes()); out.closeEntry();
        }
        assertThrows(java.io.IOException.class, () -> NativeExtractor.extract(zip, Files.createTempDirectory("natives")));
    }
}
