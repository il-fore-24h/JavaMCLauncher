package it.mclauncher.launcher;

import it.mclauncher.config.Config;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class InstallationManagerTest {
    @Test void listsOnlyVersionDirectories() throws Exception {
        Path root = Files.createTempDirectory("mclauncher-test");
        Files.createDirectories(root.resolve("versions/1.20.1"));
        Files.writeString(root.resolve("versions/README.txt"), "ignored");
        assertEquals(java.util.List.of("1.20.1"), new InstallationManager(root).installedVersions());
    }

    @Test void configHasPortableDefaults() {
        Config config = new Config();
        assertEquals("Minecraft", config.minecraftDirectory);
        assertEquals(4096, config.memory);
        assertFalse(config.closeLauncherOnGameStart);
        assertTrue(config.offlineMode);
    }
}
