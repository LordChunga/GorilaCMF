package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.ui.AppStateController;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class AjustesView extends VBox {

    private final PaymentConfigPane paymentConfigPane;
    private final AuditAndBackupPane auditAndBackupPane;
    private final AppUpdatePane appUpdatePane;

    private final Button interestsTabBtn = new Button("Intereses por Método de Pago");
    private final Button auditTabBtn = new Button("Auditoría y Backups");
    private final Button updateTabBtn = new Button("Actualizaciones y Datos");
    private final StackPane contentHost = new StackPane();

    public AjustesView(AppStateController controller) {
        setSpacing(18);

        Label title = new Label("Ajustes");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Intereses automáticos, auditoría, copias de seguridad y actualizaciones de GorillaCMF.");
        subtitle.getStyleClass().add("muted-text");
        VBox header = new VBox(4, title, subtitle);

        this.paymentConfigPane = new PaymentConfigPane(controller);
        this.auditAndBackupPane = new AuditAndBackupPane(controller);
        this.appUpdatePane = new AppUpdatePane(controller);

        interestsTabBtn.getStyleClass().add("subtab-button");
        auditTabBtn.getStyleClass().add("subtab-button");
        updateTabBtn.getStyleClass().add("subtab-button");

        interestsTabBtn.setOnAction(e -> {
            selectTab(0, paymentConfigPane);
            paymentConfigPane.refresh();
        });
        auditTabBtn.setOnAction(e -> {
            selectTab(1, auditAndBackupPane);
            auditAndBackupPane.refresh();
        });
        updateTabBtn.setOnAction(e -> {
            selectTab(2, appUpdatePane);
            appUpdatePane.refresh();
        });

        HBox subTabs = new HBox(8, interestsTabBtn, auditTabBtn, updateTabBtn);

        VBox panel = new VBox(14, subTabs, contentHost);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(18));
        VBox.setVgrow(contentHost, Priority.ALWAYS);
        VBox.setVgrow(panel, Priority.ALWAYS);

        getChildren().addAll(header, panel);
        selectTab(0, paymentConfigPane);
    }

    public void refresh() {
        paymentConfigPane.refresh();
        auditAndBackupPane.refresh();
        appUpdatePane.refresh();
    }

    private void selectTab(int idx, Node target) {
        Button[] btns = {interestsTabBtn, auditTabBtn, updateTabBtn};
        for (int i = 0; i < btns.length; i++) {
            btns[i].getStyleClass().remove("subtab-button-active");
            if (i == idx) {
                btns[i].getStyleClass().add("subtab-button-active");
            }
        }
        contentHost.getChildren().setAll(target);
    }
}
