package it.mclauncher.util;

import it.mclauncher.config.Config;
import java.net.*;
import java.net.http.HttpClient;
import java.util.*;

public final class RelaySupport {
    private RelaySupport() {}
    public static HttpClient.Builder configureHttpClient(HttpClient.Builder builder, Config config) {
        if (config == null || !config.relayEnabled) return builder;
        validate(config);
        return builder.proxy(ProxySelector.of(new InetSocketAddress(config.relayHost, config.relayPort)));
    }
    public static List<String> jvmOptions(Config config) {
        if (config == null || !config.relayEnabled) return List.of();
        validate(config);
        return List.of("-DsocksProxyHost=" + config.relayHost, "-DsocksProxyPort=" + config.relayPort, "-DsocksProxyVersion=5");
    }
    public static void validate(Config config) {
        if (config.relayHost == null || config.relayHost.isBlank()) throw new IllegalArgumentException("Host relay obbligatorio");
        if (config.relayPort < 1 || config.relayPort > 65535) throw new IllegalArgumentException("Porta relay non valida");
    }
}
