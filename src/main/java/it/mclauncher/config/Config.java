package it.mclauncher.config;

public class Config {
    public String username = "Player";
    public int memory = 4096;
    public String theme = "dark";
    public String minecraftDirectory = "Minecraft";
    public String selectedInstallation = "default";
    public boolean closeLauncherOnGameStart = false;
    public String javaPath = "";
    public boolean offlineMode = true;
    public boolean relayEnabled = false;
    /** SOCKS5 is the legacy direct mode; HTTPS is the WebSocket-over-HTTPS bridge mode. */
    public String relayMode = "SOCKS5";
    public String relayHost = "";
    public int relayPort = 1080;
    public String relayUrl = "";
    /** GITHUB_TOKEN for private Codespaces forwarded ports; never log this value. */
    public String relayToken = "";
    public int relayLocalPort = 0;
}
