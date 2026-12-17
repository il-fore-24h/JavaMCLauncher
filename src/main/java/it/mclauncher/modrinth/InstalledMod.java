package it.mclauncher.modrinth;

public class InstalledMod {
    public String projectId;
    public String versionId;
    public String fileName;
    public String title;
    public String version;
    public String loader;
    public InstalledMod() {}
    public InstalledMod(String projectId, String versionId, String fileName, String title, String version, String loader) {
        this.projectId = projectId; this.versionId = versionId; this.fileName = fileName; this.title = title; this.version = version; this.loader = loader;
    }
}
