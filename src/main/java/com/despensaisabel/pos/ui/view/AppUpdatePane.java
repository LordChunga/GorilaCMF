package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.model.UpdateInfo;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.awt.Desktop;

public class AppUpdatePane extends VBox {

    private final AppStateController controller;
    private final TextField repoField = new TextField();
    private final Label statusLbl = new Label("");
    private final Button downloadBtn = new Button("Descargar Nueva Versión");
    private String latestReleaseUrl = "";

    public AppUpdatePane(AppStateController controller) {
        this.controller = controller;
        setSpacing(14);
        setPadding(new Insets(4, 0, 0, 0));

        // System & AppData card
        VBox infoCard = new VBox(8);
        infoCard.getStyleClass().add("pos-inner-card");
        infoCard.setPadding(new Insets(16));

        String version = controller.getServices().getDatabaseConfig().getAppVersion();
        String engine = controller.getServices().getDatabaseConfig().isSqlite()
                ? "SQLite Embebido (Local, sin instalación)"
                : "Microsoft SQL Server";

        Label appTitle = new Label("GorillaCMF POS — Versión " + version);
        appTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label engineLbl = new Label("Motor de Base de Datos: " + engine);
        engineLbl.getStyleClass().add("muted-text");

        Label dataPathLbl = new Label("Carpeta de datos, configuración, backups y logs: " + AppPaths.getAppDataDir().toAbsolutePath());
        dataPathLbl.getStyleClass().add("muted-text");
        dataPathLbl.setWrapText(true);
        dataPathLbl.setStyle("-fx-font-size: 12px;");

        Button openDataDirBtn = new Button("Abrir Carpeta de Datos");
        openDataDirBtn.getStyleClass().add("rounded-button");
        UiButtonHelper.noTruncate(openDataDirBtn);
        openDataDirBtn.setOnAction(e -> openAppDataFolder());

        infoCard.getChildren().addAll(appTitle, engineLbl, dataPathLbl, openDataDirBtn);

        // GitHub Updater card
        VBox updateCard = new VBox(10);
        updateCard.getStyleClass().add("pos-inner-card");
        updateCard.setPadding(new Insets(16));

        Label updTitle = new Label("Actualizaciones Automáticas (GitHub Releases)");
        updTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        Label updDesc = new Label("Ingresá tu repositorio de GitHub (formato: usuario/repositorio). Al iniciar, GorillaCMF consultará si publicaste un nuevo release.");
        updDesc.getStyleClass().add("muted-text");
        updDesc.setWrapText(true);
        updDesc.setStyle("-fx-font-size: 12px;");

        repoField.setPromptText("Ej. tu-usuario/GorillaCMF");

        Button saveRepoBtn = new Button("Guardar Repo");
        saveRepoBtn.getStyleClass().add("rounded-button");
        saveRepoBtn.setOnAction(e -> {
            controller.getServices().getUpdateCheckService().saveGithubRepo(repoField.getText());
            statusLbl.setText("Repositorio guardado en database.properties.");
            statusLbl.setStyle("-fx-text-fill: #4ADE80; -fx-font-size: 12px;");
            controller.setStatus("Repositorio GitHub guardado.");
        });

        Button checkBtn = new Button("Buscar Actualizaciones");
        checkBtn.getStyleClass().add("primary-button");
        checkBtn.setOnAction(e -> {
            controller.getServices().getUpdateCheckService().saveGithubRepo(repoField.getText());
            checkNow();
        });

        FlowPane repoActions = UiButtonHelper.createActionBar(8, 8, saveRepoBtn, checkBtn);
        VBox repoRow = new VBox(8, repoField, repoActions);

        statusLbl.setWrapText(true);
        statusLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #B6B6C3;");

        downloadBtn.getStyleClass().add("primary-button");
        UiButtonHelper.noTruncate(downloadBtn);
        downloadBtn.setVisible(false);
        downloadBtn.setManaged(false);
        downloadBtn.setOnAction(e -> {
            try {
                controller.getServices().getUpdateCheckService().openReleasePage(latestReleaseUrl);
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        updateCard.getChildren().addAll(updTitle, updDesc, repoRow, statusLbl, downloadBtn);
        getChildren().addAll(infoCard, updateCard);
    }

    public void refresh() {
        repoField.setText(controller.getServices().getUpdateCheckService().getConfiguredRepo());
    }

    private void checkNow() {
        statusLbl.setText("Consultando GitHub Releases...");
        statusLbl.setStyle("-fx-text-fill: #B6B6C3; -fx-font-size: 12px;");
        downloadBtn.setVisible(false);
        downloadBtn.setManaged(false);

        AsyncRunner.run(
                () -> controller.getServices().getUpdateCheckService().checkForUpdates(),
                this::applyUpdateInfo,
                ex -> statusLbl.setText("Error al consultar actualizaciones: " + ex.getMessage())
        );
    }

    private void applyUpdateInfo(UpdateInfo info) {
        statusLbl.setText(info.message());
        if (info.updateAvailable()) {
            statusLbl.setStyle("-fx-text-fill: #00E676; -fx-font-size: 13px; -fx-font-weight: bold;");
            latestReleaseUrl = info.releaseUrl();
            downloadBtn.setVisible(true);
            downloadBtn.setManaged(true);
        } else {
            statusLbl.setStyle("-fx-text-fill: #B6B6C3; -fx-font-size: 12px;");
            downloadBtn.setVisible(false);
            downloadBtn.setManaged(false);
        }
    }

    private void openAppDataFolder() {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(AppPaths.getAppDataDir().toFile());
            }
        } catch (Exception ex) {
            controller.setStatus("No se pudo abrir la carpeta: " + ex.getMessage());
        }
    }
}
