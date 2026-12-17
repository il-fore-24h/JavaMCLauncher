package it.mclauncher.util;

import it.mclauncher.config.Config;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class RelaySupportTest {
    @Test void disabledRelayAddsNoJvmOptions() { assertTrue(RelaySupport.jvmOptions(new Config()).isEmpty()); }
    @Test void enabledRelayAddsSocks5Options() { Config config = new Config(); config.relayEnabled = true; config.relayHost = "relay.example"; config.relayPort = 1080; assertTrue(RelaySupport.jvmOptions(config).contains("-DsocksProxyVersion=5")); }
    @Test void invalidRelayPortIsRejected() { Config config = new Config(); config.relayEnabled = true; config.relayHost = "relay.example"; config.relayPort = 0; assertThrows(IllegalArgumentException.class, () -> RelaySupport.testConnection(config, Duration.ofMillis(10))); }
}
