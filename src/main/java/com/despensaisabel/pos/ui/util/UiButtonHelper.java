package com.despensaisabel.pos.ui.util;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Labeled;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.text.TextAlignment;

/**
 * Helpers para garantizar que los botones nunca trunquen su texto con puntos suspensivos
 * ni se corten en resoluciones reducidas.
 */
public final class UiButtonHelper {

    private UiButtonHelper() {
    }

    /**
     * Evita que JavaFX achique un botón por debajo del ancho/alto necesario para mostrar todo su texto.
     */
    public static <T extends ButtonBase> T noTruncate(T button) {
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.setMinHeight(Region.USE_PREF_SIZE);
        return button;
    }

    public static void preventTruncation(ButtonBase... buttons) {
        for (ButtonBase button : buttons) {
            if (button != null) {
                noTruncate(button);
            }
        }
    }

    /**
     * Permite que un botón con ancho restringido (por ejemplo en grillas o barras laterales)
     * envuelva su texto en varias líneas en lugar de cortarse con puntos suspensivos.
     */
    public static void enableWrapping(Labeled... controls) {
        for (Labeled control : controls) {
            if (control != null) {
                control.setWrapText(true);
                control.setTextAlignment(TextAlignment.CENTER);
                control.setMinHeight(Region.USE_PREF_SIZE);
            }
        }
    }

    /**
     * Crea una barra de acciones responsiva que envuelve automáticamente a una segunda fila
     * cuando el ancho de pantalla no alcanza, manteniendo todos los botones legibles.
     */
    public static FlowPane createActionBar(double hgap, double vgap, Node... nodes) {
        FlowPane pane = new FlowPane(hgap, vgap);
        pane.setAlignment(Pos.CENTER_LEFT);
        pane.setMinWidth(0);
        for (Node node : nodes) {
            if (node instanceof ButtonBase btn) {
                noTruncate(btn);
            }
            pane.getChildren().add(node);
        }
        return pane;
    }
}
