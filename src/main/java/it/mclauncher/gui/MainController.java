package it.mclauncher.gui;

import com.fasterxml.jackson.databind.JsonNode;
import it.mclauncher.config.*;
import it.mclauncher.launcher.*;
import it.mclauncher.modrinth.*;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public final class MainController {
    @FXML private StackPane content;
    @FXML private Label status, selectedVersion, profile, ram, downloadStatus;
    @FXML private ProgressBar downloadProgress;
    @FXML private ComboBox<String> versionBox;
    @FXML private TextField usernameField, memoryField, modSearch;
    private final ConfigManager config;
    private final InstallationManager installations;
    private final VersionManager versions;
    private final ModrinthClient modrinth;
    private final ProfileManager profiles;
    private final ModManager mods;
    private final Map<String, JsonNode> modResults = new LinkedHashMap<>();

    public MainController(ConfigManager config, InstallationManager installations) {
        this.config = config; this.installations = installations; this.versions = new VersionManager(config.get(), this::onDownloadProgress); this.modrinth = new ModrinthClient(config.get());
        this.profiles = new ProfileManager(installations.root());
        this.mods = new ModManager(installations.root(), modrinth);
    }
    @FXML public void initialize() {
        try { profiles.load(); mods.load(); } catch (IOException e) { status.setText("Configurazione profili non disponibile: " + e.getMessage()); }
        profile.setText(config.get().username); ram.setText(config.get().memory + " MB"); refreshInstalled(); showHome();
    }
    private void refreshInstalled() {
        try { versionBox.getItems().setAll(installations.installedVersions()); if (!versionBox.getItems().isEmpty()) { versionBox.getSelectionModel().select(config.get().selectedInstallation); selectedVersion.setText(versionBox.getValue()); } }
        catch (IOException e) { status.setText(e.getMessage()); }
    }
    @FXML public void showHome() { view("HOME", "Dashboard", "Scegli una versione installata e premi PLAY.", "Profili e mod sono gestibili dalle sezioni dedicate."); }
    @FXML public void showInstallations() {
        VBox box = panel("Installations", "Profili indipendenti e versioni locali");
        ListView<String> profileList = new ListView<>(FXCollections.observableArrayList(profiles.list().stream().map(p -> p.id + " — " + p.name).toList())); profileList.setPrefHeight(130);
        Button create = new Button("Nuovo profilo"), duplicate = new Button("Duplica selezionato"), delete = new Button("Elimina selezionato");
        create.setOnAction(e -> createProfile(profileList)); duplicate.setOnAction(e -> duplicateProfile(profileList)); delete.setOnAction(e -> deleteProfile(profileList));
        Button manifest = new Button("Aggiorna versioni Mojang"), install = new Button("Installa client selezionato"); manifest.setOnAction(e -> loadManifest()); install.setOnAction(e -> installSelected());
        HBox profileActions = new HBox(8, create, duplicate, delete); HBox versionActions = new HBox(8, manifest, install);
        box.getChildren().addAll(new Label("Profili"), profileList, profileActions, new Label("Versioni Minecraft"), versionBox, versionActions); view(box);
    }
    @FXML public void showMods() {
        VBox box = panel("Mods", "Ricerca e installazione tramite API pubblica Modrinth");
        modSearch = new TextField(); modSearch.setPromptText("Cerca mod..."); ComboBox<String> loader = new ComboBox<>(FXCollections.observableArrayList("fabric", "forge", "neoforge", "quilt")); loader.setValue("fabric");
        Button search = new Button("Cerca"); Button install = new Button("Installa selezionata"); ListView<String> results = new ListView<>(); results.setPrefHeight(260);
        search.setOnAction(e -> searchMods(modSearch.getText(), versionBox.getValue(), loader.getValue(), results));
        install.setOnAction(e -> installMod(results.getSelectionModel().getSelectedItem(), versionBox.getValue(), loader.getValue()));
        box.getChildren().addAll(new HBox(8, modSearch, loader, search), results, install); view(box);
    }
    @FXML public void showDownloads() { view("DOWNLOADS", "Downloads", "Le operazioni di rete vengono eseguite fuori dal thread JavaFX."); }
    @FXML public void showSettings() {
        VBox box = panel("Settings", "Preferenze persistenti");
        usernameField = new TextField(config.get().username); memoryField = new TextField(String.valueOf(config.get().memory));
        ComboBox<String> relayMode = new ComboBox<>(FXCollections.observableArrayList("SOCKS5", "HTTPS")); relayMode.setValue(config.get().relayMode == null ? "SOCKS5" : config.get().relayMode);
        TextField relayHost = new TextField(config.get().relayHost), relayPort = new TextField(String.valueOf(config.get().relayPort)), relayUrl = new TextField(config.get().relayUrl); PasswordField relayToken = new PasswordField(); relayToken.setText(config.get().relayToken);
        TextField relayLocalPort = new TextField(String.valueOf(config.get().relayLocalPort)); CheckBox relayEnabled = new CheckBox("Usa relay"); relayEnabled.setSelected(config.get().relayEnabled); Button save = new Button("Salva impostazioni"), testRelay = new Button("Testa relay");
        relayMode.valueProperty().addListener((obs, old, value) -> { boolean https = "HTTPS".equals(value); relayHost.setDisable(https); relayPort.setDisable(https); relayUrl.setDisable(!https); relayLocalPort.setDisable(!https); });
        relayMode.getSelectionModel().select(relayMode.getValue());
        testRelay.setOnAction(e -> { try { it.mclauncher.config.Config probe = new it.mclauncher.config.Config(); probe.relayEnabled = true; probe.relayMode = relayMode.getValue(); probe.relayHost = relayHost.getText().trim(); probe.relayPort = Integer.parseInt(relayPort.getText()); probe.relayUrl = relayUrl.getText().trim(); probe.relayToken = relayToken.getText().trim(); probe.relayLocalPort = Integer.parseInt(relayLocalPort.getText()); it.mclauncher.util.RelaySupport.testConnection(probe, java.time.Duration.ofSeconds(15)); status.setText("Relay " + probe.relayMode + " raggiungibile"); } catch (Exception ex) { status.setText("Relay non raggiungibile: " + ex.getMessage()); } });
        save.setOnAction(e -> { try { config.get().username = usernameField.getText().isBlank() ? "Player" : usernameField.getText(); config.get().memory = Integer.parseInt(memoryField.getText()); config.get().relayEnabled = relayEnabled.isSelected(); config.get().relayMode = relayMode.getValue(); config.get().relayHost = relayHost.getText().trim(); config.get().relayPort = Integer.parseInt(relayPort.getText()); config.get().relayUrl = relayUrl.getText().trim(); config.get().relayToken = relayToken.getText().trim(); config.get().relayLocalPort = Integer.parseInt(relayLocalPort.getText()); if (config.get().relayEnabled) it.mclauncher.util.RelaySupport.validate(config.get()); config.save(); profile.setText(config.get().username); ram.setText(config.get().memory + " MB"); status.setText("Impostazioni salvate; riavvia il launcher per applicare il relay"); } catch (Exception ex) { status.setText("Valori non validi: " + ex.getMessage()); } });
        box.getChildren().addAll(new Label("Nome giocatore"), usernameField, new Label("RAM (MB)"), memoryField, relayEnabled, new Label("Modalità relay"), relayMode, new Label("Host relay SOCKS5"), relayHost, new Label("Porta relay SOCKS5"), relayPort, new Label("URL relay HTTPS/WebSocket"), relayUrl, new Label("Token Codespaces (opzionale)"), relayToken, new Label("Porta SOCKS5 locale (0 = automatica)"), relayLocalPort, new HBox(8, testRelay, save));
        ScrollPane scroll = new ScrollPane(box); scroll.setFitToWidth(true); scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); content.getChildren().setAll(scroll);
    }
    @FXML public void showAbout() { view("ABOUT", "About", "MCLauncher Java 0.1.0", "Java 21 · JavaFX · Maven · API ufficiali Mojang · Modrinth"); }
    @FXML public void play() { String version = versionBox.getValue(); if (version == null) { status.setText("Seleziona una versione installata"); return; } try { config.get().selectedInstallation = version; config.save(); installations.launch(version, config.get()); status.setText("Minecraft avviato"); } catch (IOException e) { status.setText("Avvio non riuscito: " + e.getMessage()); } }

    private void createProfile(ListView<String> list) { TextInputDialog dialog = new TextInputDialog("nuovo-profilo"); dialog.setHeaderText("ID del nuovo profilo"); dialog.showAndWait().ifPresent(id -> { try { profiles.upsert(new InstallationProfile(id, id, versionBox.getValue() == null ? "" : versionBox.getValue(), installations.root().resolve("instances").resolve(id).toString(), config.get().memory, config.get().javaPath, "vanilla")); list.getItems().setAll(profiles.list().stream().map(p -> p.id + " — " + p.name).toList()); status.setText("Profilo creato"); } catch (Exception e) { status.setText("Profilo non creato: " + e.getMessage()); } }); }
    private void duplicateProfile(ListView<String> list) { String selected = list.getSelectionModel().getSelectedItem(); if (selected == null) return; String source = selected.split(" — ", 2)[0]; TextInputDialog dialog = new TextInputDialog(source + "-copy"); dialog.setHeaderText("ID della copia"); dialog.showAndWait().ifPresent(id -> { try { profiles.duplicate(source, id, id); list.getItems().setAll(profiles.list().stream().map(p -> p.id + " — " + p.name).toList()); status.setText("Profilo duplicato"); } catch (Exception e) { status.setText("Duplicazione fallita: " + e.getMessage()); } }); }
    private void deleteProfile(ListView<String> list) { String selected = list.getSelectionModel().getSelectedItem(); if (selected == null) return; try { profiles.delete(selected.split(" — ", 2)[0]); list.getItems().setAll(profiles.list().stream().map(p -> p.id + " — " + p.name).toList()); status.setText("Profilo eliminato"); } catch (Exception e) { status.setText("Eliminazione fallita: " + e.getMessage()); } }
    private void loadManifest() { status.setText("Download manifest Mojang..."); new Thread(() -> { try { List<JsonNode> list = versions.fetchVersions(); Platform.runLater(() -> { versionBox.getItems().setAll(list.stream().map(n -> n.path("id").asText()).filter(id -> !id.isBlank()).toList()); status.setText("Manifest aggiornato: " + list.size() + " versioni"); }); } catch (Exception e) { Platform.runLater(() -> status.setText("Manifest non disponibile: " + e.getMessage())); } }).start(); }
    private void installSelected() { String id = versionBox.getValue(); if (id == null) { status.setText("Seleziona una versione dal manifest"); return; } status.setText("Download client, librerie e asset " + id + "..."); downloadProgress.setProgress(0); new Thread(() -> { try { JsonNode v = versions.fetchVersions().stream().filter(n -> id.equals(n.path("id").asText())).findFirst().orElseThrow(); var result = versions.install(v, installations.root()); Platform.runLater(() -> { refreshInstalled(); downloadProgress.setProgress(1); downloadStatus.setText("Download completato"); status.setText("Installazione completata: " + result.libraries() + " librerie, " + result.assets() + " asset"); }); } catch (Exception e) { Platform.runLater(() -> { downloadProgress.setProgress(0); downloadStatus.setText("Download fallito"); status.setText("Installazione fallita: " + e.getMessage()); }); } }).start(); }
    private void onDownloadProgress(long downloaded, long total, Path target) { Platform.runLater(() -> { downloadProgress.setProgress(total > 0 ? Math.min(1.0, (double) downloaded / total) : -1); downloadStatus.setText("Download: " + target.getFileName() + (total > 0 ? " — " + Math.round((double) downloaded * 100 / total) + "%" : "")); }); }
    private void searchMods(String query, String gameVersion, String loader, ListView<String> results) { if (query == null || query.isBlank() || gameVersion == null || gameVersion.isBlank()) { status.setText("Seleziona prima una versione Minecraft"); return; } status.setText("Ricerca Modrinth..."); new Thread(() -> { try { var found = modrinth.search(query, gameVersion, loader); modResults.clear(); List<String> labels = new ArrayList<>(); for (JsonNode node : found) { String key = node.path("project_id").asText(); modResults.put(key, node); labels.add(key + " — " + node.path("title").asText() + " — " + node.path("description").asText()); } Platform.runLater(() -> { results.getItems().setAll(labels); status.setText(found.size() + " risultati compatibili"); }); } catch (Exception e) { Platform.runLater(() -> status.setText("Ricerca fallita: " + e.getMessage())); } }).start(); }
    private void installMod(String selected, String gameVersion, String loader) { if (selected == null) return; String projectId = selected.split(" — ", 2)[0]; status.setText("Download mod " + projectId + "..."); new Thread(() -> { try { mods.install(projectId, gameVersion, loader); Platform.runLater(() -> status.setText("Mod installata: " + projectId)); } catch (Exception e) { Platform.runLater(() -> status.setText("Installazione mod fallita: " + e.getMessage())); } }).start(); }
    private VBox panel(String title, String subtitle) { VBox b = new VBox(16); b.getStyleClass().add("panel"); b.getChildren().addAll(new Label(title), new Label(subtitle)); return b; }
    private void view(String title, String subtitle, String... body) { VBox b = panel(title, subtitle); b.getChildren().addAll(Arrays.stream(body).map(Label::new).toList()); view(b); }
    private void view(VBox b) { content.getChildren().setAll(b); }
}
