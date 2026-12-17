package it.mclauncher.modrinth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import it.mclauncher.config.Config;
import it.mclauncher.util.RelaySupport;

public final class ModrinthClient {
    private final HttpClient http; private final ObjectMapper mapper = new ObjectMapper();
    public ModrinthClient() { this(null); }
    public ModrinthClient(Config config) { this.http = RelaySupport.configureHttpClient(HttpClient.newBuilder(), config).build(); }
    public List<JsonNode> search(String query, String gameVersion, String loader) throws IOException, InterruptedException {
        String facets = "[[\"project_type:mod\"]" + (gameVersion.isBlank() ? "" : ", [\"versions:" + gameVersion + "\"]") + (loader.isBlank() ? "" : ", [\"categories:" + loader + "\"]") + "]";
        String url = "https://api.modrinth.com/v2/search?query=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8) + "&facets=" + java.net.URLEncoder.encode(facets, java.nio.charset.StandardCharsets.UTF_8);
        var response = http.send(HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "MCLauncher-Java/0.1").GET().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) throw new IOException("Modrinth HTTP " + response.statusCode());
        List<JsonNode> projects = new ArrayList<>(); for (JsonNode n : mapper.readTree(response.body()).path("hits")) projects.add(n); return projects;
    }
    public List<JsonNode> versions(String projectId, String gameVersion, String loader) throws IOException, InterruptedException {
        String url = "https://api.modrinth.com/v2/project/" + java.net.URLEncoder.encode(projectId, java.nio.charset.StandardCharsets.UTF_8) + "/version?game_versions=" + java.net.URLEncoder.encode("[\"" + gameVersion + "\"]", java.nio.charset.StandardCharsets.UTF_8) + "&loaders=" + java.net.URLEncoder.encode("[\"" + loader + "\"]", java.nio.charset.StandardCharsets.UTF_8);
        var response = http.send(HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "MCLauncher-Java/0.1").GET().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) throw new IOException("Modrinth HTTP " + response.statusCode());
        List<JsonNode> versions = new ArrayList<>(); for (JsonNode n : mapper.readTree(response.body())) versions.add(n); return versions;
    }
}
