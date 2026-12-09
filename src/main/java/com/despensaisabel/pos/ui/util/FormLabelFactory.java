package com.despensaisabel.pos.ui.util;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

public final class FormLabelFactory {

    private FormLabelFactory() {
    }

    public static HBox required(String text) {
        return required(text, false);
    }

    public static HBox requiredBold(String text) {
        return required(text, true);
    }

    public static Label optional(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted-text");
        return label;
    }

    public static Label requiredLegend() {
        Label legend = new Label("* Campos obligatorios");
        legend.setStyle("-fx-font-size: 11px; -fx-text-fill: #F87171;");
        return legend;
    }

    private static HBox required(String text, boolean bold) {
        Label label = new Label(text);
        if (bold) {
            label.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        } else {
            label.getStyleClass().add("muted-text");
        }
        Label star = new Label("*");
        star.setStyle("-fx-text-fill: #F87171; -fx-font-weight: bold; -fx-font-size: 13px;");
        HBox box = new HBox(3, label, star);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
