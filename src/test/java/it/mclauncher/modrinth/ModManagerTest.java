package it.mclauncher.modrinth;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class ModManagerTest {
    @Test void startsWithEmptyCatalog() throws Exception {
        ModManager manager = new ModManager(Files.createTempDirectory("mods-test"), new ModrinthClient());
        manager.load();
        assertTrue(manager.list().isEmpty());
    }
}
