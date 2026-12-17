package it.mclauncher.launcher;

public class InstallationProfile {
    public String id;
    public String name;
    public String minecraftVersion;
    public String gameDirectory;
    public int memory;
    public String javaPath;
    public String loader;

    public InstallationProfile() {}
    public InstallationProfile(String id, String name, String version, String gameDirectory, int memory, String javaPath, String loader) {
        this.id = id; this.name = name; this.minecraftVersion = version; this.gameDirectory = gameDirectory;
        this.memory = memory; this.javaPath = javaPath; this.loader = loader;
    }
    public InstallationProfile copy(String newId, String newName) {
        return new InstallationProfile(newId, newName, minecraftVersion, gameDirectory, memory, javaPath, loader);
    }
}
