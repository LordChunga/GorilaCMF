package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.AuditLog;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.dialog.RestoreBackupConfirmDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AuditAndBackupPane extends VBox {

    private final AppStateController controller;
    private final ObservableList<AuditLog> auditLogs = FXCollections.observableArrayList();
    private final Label backupPathLabel = new Label("Carpeta de respaldos: consultando...");
    private final Label backupFeedbackLabel = new Label("");

    public AuditAndBackupPane(AppStateController controller) {
        this.controller = controller;
        setSpacing(14);
        setPadding(new Insets(4, 0, 0, 0));

        VBox backupCard = new VBox(8);
        backupCard.getStyleClass().add("pos-inner-card");
        backupCard.setPadding(new Insets(14));

        String ext = controller.getServices().getBackupService().getBackupExtension();
        Label backupTitle = new Label("Copias de Seguridad de la Base de Datos (" + ext + ")");
        backupTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        backupPathLabel.getStyleClass().add("muted-text");
        backupPathLabel.setStyle("-fx-font-size: 12px;");
        backupPathLabel.setWrapText(true);

        backupFeedbackLabel.setStyle("-fx-font-size: 12px;");
        backupFeedbackLabel.setWrapText(true);
        backupFeedbackLabel.setVisible(false);
        backupFeedbackLabel.setManaged(false);

        Button quickBackupBtn = new Button("Crear Backup Ahora");
        quickBackupBtn.getStyleClass().add("primary-button");
        quickBackupBtn.setOnAction(e -> runBackup(null));

        Button customBackupBtn = new Button("Guardar en Otra Carpeta...");
        customBackupBtn.getStyleClass().add("rounded-button");
        customBackupBtn.setOnAction(e -> chooseAndRunBackup());

        Button restoreBackupBtn = new Button("Importar / Restaurar Backup...");
        restoreBackupBtn.getStyleClass().add("warning-button");
        restoreBackupBtn.setOnAction(e -> chooseAndRestoreBackup());

        Button openFolderBtn = new Button("Abrir Carpeta");
        openFolderBtn.getStyleClass().add("pos-secondary-button");
        openFolderBtn.setOnAction(e -> openBackupFolder());

        FlowPane backupBtns = UiButtonHelper.createActionBar(8, 8, quickBackupBtn, customBackupBtn, restoreBackupBtn, openFolderBtn);
        backupCard.getChildren().addAll(backupTitle, backupPathLabel, backupBtns, backupFeedbackLabel);

        Label auditTitle = new Label("Registro de Auditoría (Últimas 150 acciones)");
        auditTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        auditTitle.setWrapText(true);
        HBox.setHgrow(auditTitle, Priority.ALWAYS);
        Button refreshBtn = new Button("Actualizar Log");
        refreshBtn.getStyleClass().add("rounded-button");
        UiButtonHelper.noTruncate(refreshBtn);
        refreshBtn.setOnAction(e -> refresh());
        HBox auditHeader = new HBox(10, auditTitle, refreshBtn);
        auditHeader.setAlignment(Pos.CENTER_LEFT);

        TableView<AuditLog> table = new TableView<>(auditLogs);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay eventos registrados aún."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<AuditLog, String> fechaCol = new TableColumn<>("Fecha");
        fechaCol.setPrefWidth(135);
        fechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaFormatted()));

        TableColumn<AuditLog, String> accionCol = new TableColumn<>("Acción");
        accionCol.setPrefWidth(165);
        accionCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAccion()));

        TableColumn<AuditLog, String> entidadCol = new TableColumn<>("Entidad");
        entidadCol.setPrefWidth(100);
        entidadCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEntidad()));

        TableColumn<AuditLog, String> detalleCol = new TableColumn<>("Detalle");
        detalleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDetalle()));

        table.getColumns().addAll(List.of(fechaCol, accionCol, entidadCol, detalleCol));

        getChildren().addAll(backupCard, auditHeader, table);
    }

    public void refresh() {
        AsyncRunner.run(
                () -> controller.getServices().getBackupService().getDefaultBackupDirectory(),
                dir -> backupPathLabel.setText("Backup automático diario activo • Carpeta: " + dir),
                ex -> backupPathLabel.setText("No se pudo leer la ruta de backup.")
        );

        AsyncRunner.run(
                () -> controller.getServices().getAuditService().getRecentLogs(150),
                auditLogs::setAll,
                ex -> controller.setStatus("Error al cargar auditoría: " + ex.getMessage())
        );
    }

    private void chooseAndRunBackup() {
        String ext = controller.getServices().getBackupService().getBackupExtension();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar copia de seguridad (" + ext + ")");
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"));
        chooser.setInitialFileName("GorillaCMF_" + stamp + ext);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Backup (*" + ext + ")", "*" + ext));
        File file = chooser.showSaveDialog(getScene() != null ? getScene().getWindow() : null);
        if (file != null) {
            runBackup(file.toPath());
        }
    }

    private void chooseAndRestoreBackup() {
        String ext = controller.getServices().getBackupService().getBackupExtension();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Seleccionar copia de seguridad para importar (" + ext + ")");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Backup GorillaCMF (*" + ext + ")", "*" + ext));

        try {
            Path defaultDir = Path.of(controller.getServices().getBackupService().getDefaultBackupDirectory());
            if (Files.isDirectory(defaultDir)) {
                chooser.setInitialDirectory(defaultDir.toFile());
            }
        } catch (Exception ignored) {
        }

        File file = chooser.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }

        Path selectedPath = file.toPath();
        RestoreBackupConfirmDialog dialog = new RestoreBackupConfirmDialog(
                selectedPath,
                () -> {
                    controller.closeModal();
                    runRestore(selectedPath);
                },
                controller::closeModal
        );
        controller.showModal(dialog, true);
    }

    private void runBackup(Path customPath) {
        controller.setStatus("Creando copia de seguridad...");
        showFeedback("Creando copia de seguridad...", false);
        AsyncRunner.run(
                () -> controller.getServices().getBackupService().createManualBackup(customPath),
                createdPath -> {
                    String msg = "Backup creado exitosamente: " + createdPath.getFileName();
                    controller.setStatus(msg);
                    showFeedback(msg, false);
                    refresh();
                },
                ex -> {
                    String msg = "Error en backup: " + ex.getMessage();
                    controller.setStatus(msg);
                    showFeedback(msg, true);
                }
        );
    }

    private void runRestore(Path backupFile) {
        controller.setStatus("Importando copia de seguridad...");
        showFeedback("Validando e importando backup " + backupFile.getFileName() + "...", false);
        AsyncRunner.run(
                () -> controller.getServices().getBackupService().restoreFromBackup(backupFile),
                safetyPath -> {
                    String msg = "Backup restaurado correctamente (" + backupFile.getFileName()
                            + "). Respaldo previo guardado en: " + safetyPath.getFileName();
                    controller.setStatus("Copia de seguridad restaurada correctamente.");
                    showFeedback(msg, false);
                    controller.refreshCajaTotal();
                    controller.notifyDataChanged();
                    refresh();
                },
                ex -> {
                    String msg = "No se pudo importar el backup: " + ex.getMessage();
                    controller.setStatus(msg);
                    showFeedback(msg, true);
                }
        );
    }

    private void openBackupFolder() {
        try {
            Path dir = Path.of(controller.getServices().getBackupService().getDefaultBackupDirectory());
            if (Files.isDirectory(dir) && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile());
            }
        } catch (Exception ex) {
            showFeedback("No se pudo abrir la carpeta de backups: " + ex.getMessage(), true);
        }
    }

    private void showFeedback(String message, boolean isError) {
        backupFeedbackLabel.setText(message);
        backupFeedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (isError ? "#F87171;" : "#4ADE80;"));
        backupFeedbackLabel.setVisible(true);
        backupFeedbackLabel.setManaged(true);
    }
}
