package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class AjustesView extends VBox {

    private final ArcaConfigPane arcaConfigPane;
    private final PaymentConfigPane paymentConfigPane;
    private final AuditAndBackupPane auditAndBackupPane;
    private final AppUpdatePane appUpdatePane;

    private final Button arcaTabBtn = new Button("Facturación ARCA");
    private final Button interestsTabBtn = new Button("Intereses por Método de Pago");
    private final Button auditTabBtn = new Button("Auditoría y Backups");
    private final Button updateTabBtn = new Button("Actualizaciones y Datos");
    private final StackPane contentHost = new StackPane();

    public AjustesView(AppStateController controller) {
        setSpacing(18);

        Label title = new Label("Ajustes");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Facturación electrónica ARCA, intereses automáticos, auditoría, copias de seguridad y actualizaciones.");
        subtitle.getStyleClass().add("muted-text");
        subtitle.setWrapText(true);
        VBox header = new VBox(4, title, subtitle);

        this.arcaConfigPane = new ArcaConfigPane(controller);
        this.paymentConfigPane = new PaymentConfigPane(controller);
        this.auditAndBackupPane = new AuditAndBackupPane(controller);
        this.appUpdatePane = new AppUpdatePane(controller);

        arcaTabBtn.getStyleClass().add("subtab-button");
        interestsTabBtn.getStyleClass().add("subtab-button");
        auditTabBtn.getStyleClass().add("subtab-button");
        updateTabBtn.getStyleClass().add("subtab-button");

        arcaTabBtn.setOnAction(e -> {
            selectTab(0, arcaConfigPane);
            arcaConfigPane.refresh();
        });
        interestsTabBtn.setOnAction(e -> {
            selectTab(1, paymentConfigPane);
            paymentConfigPane.refresh();
        });
        auditTabBtn.setOnAction(e -> {
            selectTab(2, auditAndBackupPane);
            auditAndBackupPane.refresh();
        });
        updateTabBtn.setOnAction(e -> {
            selectTab(3, appUpdatePane);
            appUpdatePane.refresh();
        });

        FlowPane subTabs = UiButtonHelper.createActionBar(8, 8, arcaTabBtn, interestsTabBtn, auditTabBtn, updateTabBtn);

        VBox panel = new VBox(14, subTabs, contentHost);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(18));
        VBox.setVgrow(contentHost, Priority.ALWAYS);
        VBox.setVgrow(panel, Priority.ALWAYS);

        getChildren().addAll(header, panel);
        selectTab(0, arcaConfigPane);
    }

    public void openArcaTab() {
        selectTab(0, arcaConfigPane);
        arcaConfigPane.refresh();
    }

    public void refresh() {
        arcaConfigPane.refresh();
        paymentConfigPane.refresh();
        auditAndBackupPane.refresh();
        appUpdatePane.refresh();
    }

    private void selectTab(int idx, Node target) {
        Button[] btns = {arcaTabBtn, interestsTabBtn, auditTabBtn, updateTabBtn};
        for (int i = 0; i < btns.length; i++) {
            btns[i].getStyleClass().remove("subtab-button-active");
            if (i == idx) {
                btns[i].getStyleClass().add("subtab-button-active");
            }
        }
        contentHost.getChildren().setAll(target);
    }
}
