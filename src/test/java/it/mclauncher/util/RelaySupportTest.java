package it.mclauncher.util;

import it.mclauncher.config.Config;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RelaySupportTest {
    @Test void disabledRelayAddsNoJvmOptions() {
        assertTrue(RelaySupport.jvmOptions(new Config()).isEmpty());
    }
    @Test void enabledRelayAddsSocks5Options() {
        Config config = new Config(); config.relayEnabled = true; config.relayHost = "relay.example"; config.relayPort = 1080;
        assertTrue(RelaySupport.jvmOptions(config).contains("-DsocksProxyVersion=5"));
    }
}
