package com.despensaisabel.pos.ui.util;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;

public interface DwmapiNative extends Library {

    DwmapiNative INSTANCE = Native.load("dwmapi", DwmapiNative.class);

    int DwmSetWindowAttribute(Pointer hwnd, int dwAttribute, IntByReference pvAttribute, int cbAttribute);
}
