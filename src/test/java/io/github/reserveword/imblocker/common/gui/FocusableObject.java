package io.github.reserveword.imblocker.common.gui;

/** Minimal IMBlocker 5.6.3 contract used by the focus bridge tests. */
public interface FocusableObject {
    default void deliverFocus() {
        FocusManager.setFocusOwner(this);
        updateIMState();
    }

    default void lostFocus() {
        FocusManager.setFocusOwner(null);
    }

    default boolean isTrulyFocused() {
        return FocusManager.getFocusOwner() == this;
    }

    default void updateIMState() {
    }

    default void updateEnglishState() {
    }

    boolean getPreferredState();

    default boolean getPreferredEnglishState() {
        return false;
    }

    Rectangle getBoundsAbs();

    Point getCaretPos();

    default int getFontHeight() {
        return 8;
    }

    double getGuiScale();
}
