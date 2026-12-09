package com.despensaisabel.pos.ui.util;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;

public interface User32Native extends Library {

    User32Native INSTANCE = Native.load("user32", User32Native.class);

    Pointer FindWindowW(WString lpClassName, WString lpWindowName);

    Pointer GetActiveWindow();
}
