package it.mclauncher.launcher;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MinecraftLaunchCommandTest {
    @Test void offlineSessionIsDeterministicAndNeedsNoNetwork() {
        var first = MinecraftLaunchCommand.Session.offline("Player");
        var second = MinecraftLaunchCommand.Session.offline("Player");
        assertEquals(first.uuid(), second.uuid());
        assertEquals("0", first.accessToken());
        assertEquals("legacy", first.userType());
    }
}
