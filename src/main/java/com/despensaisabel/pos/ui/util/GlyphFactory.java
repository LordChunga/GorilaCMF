package com.despensaisabel.pos.ui.util;

import javafx.scene.control.Label;

public final class GlyphFactory {

    private GlyphFactory() {
    }

    public static Label create(String glyph, double fontSize, String colorHex) {
        Label label = new Label(glyph);
        label.getStyleClass().add("icon-glyph");
        StringBuilder style = new StringBuilder("-fx-font-size: ").append(fontSize).append("px;");
        if (colorHex != null && !colorHex.isBlank()) {
            style.append(" -fx-text-fill: ").append(colorHex).append(";");
        }
        label.setStyle(style.toString());
        return label;
    }
}
