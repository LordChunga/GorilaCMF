package com.despensaisabel.pos.ui;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.view.MainLayoutView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;
import java.net.URL;

public class PosApplication extends Application {

    private AppServices services;

    @Override
    public void start(Stage stage) {
        this.services = new AppServices();
        MainLayoutView root = new MainLayoutView(services);

        Scene scene = new Scene(root, 1280, 820);
        URL cssUrl = getClass().getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        InputStream iconStream = getClass().getResourceAsStream("/images/gorillacmf_logo.png");
        if (iconStream != null) {
            stage.getIcons().add(new Image(iconStream));
        }

        stage.setTitle("GorillaCMF - Punto de Venta");
        stage.setMinWidth(1120);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();

        initializeDatabaseAsync(services, root);
    }

    @Override
    public void stop() {
        AsyncRunner.shutdown();
        if (services != null) {
            services.shutdown();
        }
    }

    private void initializeDatabaseAsync(AppServices appServices, MainLayoutView root) {
        String engine = appServices.getDatabaseConfig().isSqlite() ? "SQLite local" : "SQL Server";
        root.setStatusMessage("Iniciando base de datos (" + engine + ")...");
        Thread initThread = new Thread(() -> {
            try {
                appServices.getSchemaInitializer().initialize();
                Platform.runLater(root::loadInitialData);
            } catch (Exception ex) {
                AppPaths.appendLog("ERROR", "Fallo al iniciar base de datos: " + ex.getMessage());
                Platform.runLater(() ->
                        root.setStatusMessage("Error al conectar la base de datos: " + ex.getMessage()));
            }
        }, "db-init-thread");
        initThread.setDaemon(true);
        initThread.start();
    }
}
