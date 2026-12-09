package com.despensaisabel.pos.ui.util;

import javafx.application.Platform;
import javafx.scene.control.TextField;

public final class NumericFieldHelper {

    private NumericFieldHelper() {
    }

    /**
     * Selecciona automáticamente el contenido al enfocar o hacer clic cuando el campo tiene "0"
     * (u otro valor por defecto) para que al escribir se reemplace sin borrar manualmente el cero.
     */
    public static void enableAutoSelect(TextField field) {
        if (field == null) {
            return;
        }
        field.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
            if (isNowFocused && !field.getText().isEmpty()) {
                Platform.runLater(field::selectAll);
            }
        });
        field.setOnMouseClicked(e -> {
            if (e.getClickCount() == 1 && isDefaultZero(field.getText())) {
                Platform.runLater(field::selectAll);
            }
        });
    }

    public static void enableAutoSelect(TextField... fields) {
        if (fields == null) {
            return;
        }
        for (TextField field : fields) {
            enableAutoSelect(field);
        }
    }

    private static boolean isDefaultZero(String text) {
        if (text == null) {
            return false;
        }
        String trimmed = text.trim();
        return "0".equals(trimmed)
                || "0.0".equals(trimmed)
                || "0.00".equals(trimmed)
                || "0,0".equals(trimmed)
                || "0,00".equals(trimmed);
    }
}
