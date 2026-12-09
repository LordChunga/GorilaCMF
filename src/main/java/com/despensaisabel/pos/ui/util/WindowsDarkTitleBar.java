package com.despensaisabel.pos.ui.util;

import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.ptr.IntByReference;
import javafx.application.Platform;
import javafx.stage.Stage;

public final class WindowsDarkTitleBar {

    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1 = 19;
    private static final int DWMWA_USE_IMMERSIVE_DARK_MODE = 20;
    private static final int DWMWA_CAPTION_COLOR = 35;
    private static final int DWMWA_TEXT_COLOR = 36;

    // COLORREF formato 0x00BBGGRR: negro/oscuro (#121212) y texto blanco (#FFFFFF)
    private static final int DARK_CAPTION_COLORREF = 0x00121212;
    private static final int WHITE_TEXT_COLORREF = 0x00FFFFFF;

    private WindowsDarkTitleBar() {
    }

    public static void apply(Stage stage) {
        if (stage == null) {
            return;
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("win")) {
            return;
        }
        Platform.runLater(() -> applyNative(stage.getTitle()));
    }

    private static void applyNative(String windowTitle) {
        try {
            Pointer hwnd = null;
            if (windowTitle != null && !windowTitle.isBlank()) {
                hwnd = User32Native.INSTANCE.FindWindowW(null, new WString(windowTitle));
            }
            if (hwnd == null) {
                hwnd = User32Native.INSTANCE.GetActiveWindow();
            }
            if (hwnd == null) {
                return;
            }

            IntByReference enableDark = new IntByReference(1);
            DwmapiNative.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, enableDark, 4);
            DwmapiNative.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1, enableDark, 4);

            IntByReference captionColor = new IntByReference(DARK_CAPTION_COLORREF);
            DwmapiNative.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_CAPTION_COLOR, captionColor, 4);

            IntByReference textColor = new IntByReference(WHITE_TEXT_COLORREF);
            DwmapiNative.INSTANCE.DwmSetWindowAttribute(hwnd, DWMWA_TEXT_COLOR, textColor, 4);
        } catch (Throwable ignored) {
            // En versiones de Windows sin soporte DWMWA_CAPTION_COLOR simplemente mantiene el modo nativo
        }
    }
}
