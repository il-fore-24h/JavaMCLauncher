package it.mclauncher;

import it.mclauncher.config.*; import it.mclauncher.gui.MainController; import it.mclauncher.launcher.*;
import javafx.application.Application; import javafx.fxml.FXMLLoader; import javafx.scene.Scene; import javafx.stage.Stage; import java.nio.file.*; import java.io.*;

public final class Main extends Application {
    @Override public void start(Stage stage) throws Exception {
        Path base = Path.of(System.getProperty("user.dir"), "Minecraft"); Files.createDirectories(base);
        ConfigManager config = new ConfigManager(base); config.load();
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        loader.setControllerFactory(type -> type == MainController.class ? new MainController(config, new InstallationManager(base)) : null);
        Scene scene = new Scene(loader.load(), 1180, 760); scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
        stage.setTitle("MCLauncher Java"); stage.setMinWidth(980); stage.setMinHeight(640); stage.setScene(scene); stage.show();
    }
    public static void main(String[] args) {
        try { launch(args); }
        catch (Throwable error) {
            try {
                Path log = Path.of(System.getProperty("user.home"), "MCLauncherJava-error.log");
                try (var writer = Files.newBufferedWriter(log)) { error.printStackTrace(new PrintWriter(writer)); }
            } catch (IOException ignored) { }
            throw error;
        }
    }
}
