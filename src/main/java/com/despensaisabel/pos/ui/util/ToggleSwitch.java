package com.despensaisabel.pos.ui.util;

import javafx.animation.TranslateTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Interruptor visual estilo switch (ON / OFF) para configuraciones.
 */
public class ToggleSwitch extends StackPane {

    private static final double WIDTH = 52;
    private static final double HEIGHT = 28;
    private static final double THUMB_RADIUS = 10.5;
    private static final double TRAVEL = (WIDTH - HEIGHT) / 2.0;

    private final BooleanProperty selected = new SimpleBooleanProperty(false);
    private final Rectangle track = new Rectangle(WIDTH, HEIGHT);
    private final Circle thumb = new Circle(THUMB_RADIUS);

    public ToggleSwitch() {
        setMinSize(WIDTH, HEIGHT);
        setPrefSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
        setAlignment(Pos.CENTER);
        setCursor(Cursor.HAND);

        track.setArcWidth(HEIGHT);
        track.setArcHeight(HEIGHT);
        track.setStrokeWidth(1.2);

        thumb.setFill(Color.WHITE);
        thumb.setTranslateX(-TRAVEL);

        getChildren().addAll(track, thumb);
        applyVisualState(false, false);

        setOnMouseClicked(e -> setSelected(!isSelected()));
        selected.addListener((obs, oldVal, newVal) -> applyVisualState(Boolean.TRUE.equals(newVal), true));
    }

    public BooleanProperty selectedProperty() {
        return selected;
    }

    public boolean isSelected() {
        return selected.get();
    }

    public void setSelected(boolean value) {
        selected.set(value);
    }

    /**
     * Cambia el estado sin disparar animación (útil al cargar datos iniciales).
     */
    public void setSelectedQuiet(boolean value) {
        selected.set(value);
        applyVisualState(value, false);
    }

    private void applyVisualState(boolean on, boolean animate) {
        if (on) {
            track.setFill(Color.web("#00C853"));
            track.setStroke(Color.web("#00E676"));
        } else {
            track.setFill(Color.web("#2E2E3A"));
            track.setStroke(Color.web("#4A4A5C"));
        }

        double targetX = on ? TRAVEL : -TRAVEL;
        if (animate) {
            TranslateTransition tt = new TranslateTransition(Duration.millis(140), thumb);
            tt.setToX(targetX);
            tt.play();
        } else {
            thumb.setTranslateX(targetX);
        }
    }
}
