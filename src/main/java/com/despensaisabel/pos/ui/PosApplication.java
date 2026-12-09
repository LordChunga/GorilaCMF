package com.despensaisabel.pos.ui;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.WindowsDarkTitleBar;
import com.despensaisabel.pos.ui.view.MainLayoutView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.InputStream;
import java.net.URL;

public class PosApplication extends Application {

    private AppServices services;

    @Override
    public void start(Stage stage) {
        this.services = new AppServices();
        MainLayoutView root = new MainLayoutView(services);

        Rectangle2D visualBounds = Screen.getPrimary().getVisualBounds();
        double availW = visualBounds.getWidth();
        double availH = visualBounds.getHeight();

        double initialWidth = Math.min(1240, Math.max(880, availW - 24));
        double initialHeight = Math.min(760, Math.max(560, availH - 40));

        Scene scene = new Scene(root, initialWidth, initialHeight);
        URL cssUrl = getClass().getResource("/styles/app.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        InputStream iconStream = getClass().getResourceAsStream("/images/gorillacmf_logo.png");
        if (iconStream != null) {
            stage.getIcons().add(new Image(iconStream));
        }

        stage.setTitle("GorillaCMF - Punto de Venta");
        stage.setMinWidth(Math.min(920, availW - 16));
        stage.setMinHeight(Math.min(560, availH - 24));
        stage.setScene(scene);

        // Posicionar siempre dentro del área visible (barra superior garantizada)
        double posX = visualBounds.getMinX() + Math.max(0, (availW - initialWidth) / 2.0);
        double posY = visualBounds.getMinY() + Math.max(0, (availH - initialHeight) / 2.0);
        stage.setX(posX);
        stage.setY(posY);

        // En pantallas de notebook (altura útil <= 820 o ancho <= 1400) iniciar maximizada con barra superior visible
        if (availH <= 820 || availW <= 1400) {
            stage.setMaximized(true);
        }

        stage.show();
        WindowsDarkTitleBar.apply(stage);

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
