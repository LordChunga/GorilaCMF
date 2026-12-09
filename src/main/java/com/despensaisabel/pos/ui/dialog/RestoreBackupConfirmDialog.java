package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.nio.file.Path;

public class RestoreBackupConfirmDialog extends VBox {

    public RestoreBackupConfirmDialog(Path selectedFile, Runnable onConfirm, Runnable onCancel) {
        getStyleClass().add("modal-card");
        setPrefWidth(480);
        setMaxWidth(480);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(12);
        setPadding(new Insets(24));

        Label icon = GlyphFactory.create("\uE7BA", 22, "#FBBF24");
        Label title = new Label("Confirmar Restauración de Backup");
        title.getStyleClass().add("modal-title");
        HBox header = new HBox(10, icon, title);
        header.setAlignment(Pos.CENTER_LEFT);

        Label fileLbl = new Label("Archivo seleccionado: " + selectedFile.getFileName());
        fileLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #38BDF8;");
        fileLbl.setWrapText(true);

        Label warningLbl = new Label(
                "Al importar esta copia de seguridad se reemplazarán los datos actuales (productos, ventas, clientes, compras, caja y configuración) por los del archivo elegido.");
        warningLbl.setWrapText(true);
        warningLbl.setStyle("-fx-font-size: 12.5px;");

        Label safetyLbl = new Label(
                "Seguridad automática: GorillaCMF creará primero un respaldo de tu base actual (GorillaCMF_PRE_RESTORE_...) antes de restaurar, y actualizará el esquema automáticamente si el backup es de una versión anterior.");
        safetyLbl.getStyleClass().add("muted-text");
        safetyLbl.setWrapText(true);
        safetyLbl.setStyle("-fx-font-size: 11.5px;");

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> onCancel.run());

        Button confirmBtn = new Button("Sí, Restaurar Backup");
        confirmBtn.getStyleClass().add("primary-button");
        confirmBtn.setMaxWidth(Double.MAX_VALUE);
        confirmBtn.setOnAction(e -> onConfirm.run());

        HBox actions = new HBox(10, cancelBtn, confirmBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(confirmBtn, Priority.ALWAYS);
        VBox.setMargin(actions, new Insets(8, 0, 0, 0));

        getChildren().addAll(header, fileLbl, warningLbl, safetyLbl, actions);
    }
}
