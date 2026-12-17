package it.mclauncher.launcher;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class ProfileManagerTest {
    @Test void createsDefaultAndPersistsDuplicate() throws Exception {
        Path root = Files.createTempDirectory("profiles-test");
        ProfileManager manager = new ProfileManager(root); manager.load();
        assertTrue(manager.find("default").isPresent());
        manager.duplicate("default", "fabric-test", "Fabric Test");
        ProfileManager reloaded = new ProfileManager(root); reloaded.load();
        assertEquals("Fabric Test", reloaded.find("fabric-test").orElseThrow().name);
    }

    @Test void protectsDefaultAndRejectsUnsafeIds() throws Exception {
        ProfileManager manager = new ProfileManager(Files.createTempDirectory("profiles-test")); manager.load();
        assertThrows(IllegalArgumentException.class, () -> manager.delete("default"));
        assertThrows(IllegalArgumentException.class, () -> manager.duplicate("default", "../escape", "Bad"));
    }
}
