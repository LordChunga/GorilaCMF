package com.despensaisabel.pos.ui.dialog;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

public class ModalOverlayHost extends StackPane {

    private final Region backdrop;
    private boolean closableByBackdrop;

    public ModalOverlayHost() {
        this.backdrop = new Region();
        this.backdrop.getStyleClass().add("modal-backdrop");
        this.backdrop.setOnMouseClicked(e -> closeIfClosable());

        setAlignment(Pos.CENTER);
        setVisible(false);
        setManaged(false);
    }

    public void show(Node content, boolean closableByBackdrop) {
        this.closableByBackdrop = closableByBackdrop;
        getChildren().setAll(backdrop, content);
        setManaged(true);
        setVisible(true);
    }

    public void closeIfClosable() {
        if (closableByBackdrop) {
            close();
        }
    }

    public void close() {
        getChildren().clear();
        setVisible(false);
        setManaged(false);
    }
}
