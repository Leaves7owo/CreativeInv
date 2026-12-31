package io.github.reserveword.imblocker.common.gui;

public final class FocusManager {
    private static FocusableObject focusOwner;
    private static double windowPixelDensity = 1.0;

    private FocusManager() {
    }

    public static FocusableObject getFocusOwner() {
        return focusOwner;
    }

    public static void setFocusOwner(FocusableObject owner) {
        focusOwner = owner;
    }

    public static double getWindowPixelDensity() {
        return windowPixelDensity;
    }

    public static void setWindowPixelDensity(double density) {
        windowPixelDensity = density;
    }

    public static boolean isTrackingFocus() {
        return true;
    }
}
