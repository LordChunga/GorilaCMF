package com.despensaisabel.pos.ui;

import com.despensaisabel.pos.ui.view.MainLayoutView;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ButtonLayoutResponsivenessTest {

    @BeforeAll
    static void initJavaFx() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX toolkit failed to start");
    }

    @Test
    void buttonsNeverTruncateOrClipAcrossResolutions() throws Exception {
        double[][] resolutions = {
                {920, 560},
                {1024, 640},
                {1240, 760},
                {1366, 768}
        };

        AtomicReference<Throwable> error = new AtomicReference<>();
        List<String> violations = new ArrayList<>();
        int[] checkedCount = {0};
        CountDownLatch latch = new CountDownLatch(1);

        Platform.runLater(() -> {
            AppServices services = null;
            try {
                services = new AppServices();
                MainLayoutView root = new MainLayoutView(services);
                Scene scene = new Scene(root, 1240, 760);
                URL cssUrl = getClass().getResource("/styles/app.css");
                if (cssUrl != null) {
                    scene.getStylesheets().add(cssUrl.toExternalForm());
                }

                // Collect sidebar nav buttons so we can visit all 6 tabs
                List<Button> navButtons = new ArrayList<>();
                collectButtons(root, navButtons);
                List<Button> tabButtons = navButtons.stream()
                        .filter(b -> b.getStyleClass().contains("nav-button"))
                        .toList();

                for (double[] res : resolutions) {
                    double w = res[0];
                    double h = res[1];
                    root.resize(w, h);

                    for (int tabIdx = 0; tabIdx < tabButtons.size(); tabIdx++) {
                        tabButtons.get(tabIdx).fire();
                        root.applyCss();
                        root.layout();
                        // Second layout pass for FlowPane height/width convergence
                        root.applyCss();
                        root.layout();

                        List<Button> visibleButtons = new ArrayList<>();
                        collectButtons(root, visibleButtons);

                        for (Button btn : visibleButtons) {
                            if (!btn.isVisible() || !btn.isManaged()) {
                                continue;
                            }
                            if (btn.getHeight() > 64.0) {
                                violations.add(String.format(
                                        "[%.0fx%.0f tab=%d] Button '%s' unexpectedly tall: height=%.1f",
                                        w, h, tabIdx, btn.getText(), btn.getHeight()));
                            }
                            String text = btn.getText();
                            if (text == null || text.isBlank()) {
                                continue;
                            }
                            double actualW = btn.getWidth();
                            double prefW = btn.prefWidth(-1);
                            if (actualW <= 0) {
                                continue;
                            }
                            checkedCount[0]++;
                            if (!btn.isWrapText() && actualW + 1.0 < prefW) {
                                violations.add(String.format(
                                        "[%.0fx%.0f tab=%d] Button '%s' truncated: width=%.1f < prefWidth=%.1f",
                                        w, h, tabIdx, text, actualW, prefW));
                            }
                            Bounds sceneBounds = btn.localToScene(btn.getBoundsInLocal());
                            if (sceneBounds != null && sceneBounds.getMaxX() > w + 2.0) {
                                violations.add(String.format(
                                        "[%.0fx%.0f tab=%d] Button '%s' clipped right edge: maxX=%.1f > %.0f",
                                        w, h, tabIdx, text, sceneBounds.getMaxX(), w));
                            }
                        }
                        // Also visit any sub-tabs (e.g. Métricas & Ajustes)
                        List<Button> subTabs = visibleButtons.stream()
                                .filter(b -> b.getStyleClass().contains("subtab-button"))
                                .toList();
                        for (Button subTab : subTabs) {
                            subTab.fire();
                            root.applyCss();
                            root.layout();
                            root.applyCss();
                            root.layout();

                            List<Button> subButtons = new ArrayList<>();
                            collectButtons(root, subButtons);
                            for (Button btn : subButtons) {
                                if (!btn.isVisible() || !btn.isManaged()) {
                                    continue;
                                }
                                String text = btn.getText();
                                if (text == null || text.isBlank() || btn.getWidth() <= 0) {
                                    continue;
                                }
                                checkedCount[0]++;
                                double actualW = btn.getWidth();
                                double prefW = btn.prefWidth(-1);
                                if (!btn.isWrapText() && actualW + 1.0 < prefW) {
                                    violations.add(String.format(
                                            "[%.0fx%.0f tab=%d sub='%s'] Button '%s' truncated: width=%.1f < prefWidth=%.1f",
                                            w, h, tabIdx, subTab.getText(), text, actualW, prefW));
                                }
                                Bounds sceneBounds = btn.localToScene(btn.getBoundsInLocal());
                                if (sceneBounds != null && sceneBounds.getMaxX() > w + 2.0) {
                                    violations.add(String.format(
                                            "[%.0fx%.0f tab=%d sub='%s'] Button '%s' clipped right edge: maxX=%.1f > %.0f",
                                            w, h, tabIdx, subTab.getText(), text, sceneBounds.getMaxX(), w));
                                }
                            }
                        }
                    }
                }
            } catch (Throwable t) {
                error.set(t);
            } finally {
                if (services != null) {
                    services.shutdown();
                }
                latch.countDown();
            }
        });

        assertTrue(latch.await(20, TimeUnit.SECONDS), "FX layout verification timed out");
        if (error.get() != null) {
            throw new RuntimeException(error.get());
        }
        assertTrue(checkedCount[0] >= 50, "Expected to inspect at least 50 buttons, inspected: " + checkedCount[0]);
        assertTrue(violations.isEmpty(), "Button layout violations found:\n" + String.join("\n", violations));
    }

    private static void collectButtons(Parent parent, List<Button> out) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (!child.isVisible() || !child.isManaged()) {
                continue;
            }
            if (child instanceof Button btn) {
                out.add(btn);
            }
            if (child instanceof Parent p) {
                collectButtons(p, out);
            }
        }
    }
}
