package io.github.reserveword.imblocker.common.gui;

public class FocusContainer implements FocusableObject {
    public static final FocusContainer MINECRAFT = new FocusContainer(true);

    public int requestCount;
    public int removeCount;
    private boolean focused;
    private boolean preferredState = true;
    private double guiScaleFactor = 1.0;
    private FocusableWidget focusedWidget;

    public FocusContainer(boolean focused) {
        this.focused = focused;
    }

    public void requestFocus(FocusableWidget toFocus) {
        this.requestCount++;
        if (this.focusedWidget != toFocus) {
            if (this.focused && this.focusedWidget != null) {
                this.focusedWidget.lostFocus();
            }
            this.focusedWidget = toFocus;
            if (this.focused && toFocus != null) {
                toFocus.deliverFocus();
            }
        }
    }

    public void removeFocus(FocusableWidget toRemove) {
        this.removeCount++;
        if (this.focusedWidget == toRemove) {
            if (this.focused && this.focusedWidget != null) {
                this.focusedWidget.lostFocus();
                FocusableObject.super.deliverFocus();
            }
            this.focusedWidget = null;
        }
    }

    public void clearFocus() {
        if (this.focusedWidget != null) {
            if (this.focused) {
                this.focusedWidget.lostFocus();
                FocusableObject.super.deliverFocus();
            }
            this.focusedWidget = null;
        }
    }

    public FocusableWidget getFocusedWidget() {
        return this.focusedWidget;
    }

    public void setGuiScaleFactor(double factor) {
        this.guiScaleFactor = factor;
    }

    public double getInternalGuiScale() {
        return this.guiScaleFactor;
    }

    @Override
    public boolean getPreferredState() {
        return this.preferredState;
    }

    @Override
    public double getGuiScale() {
        return getInternalGuiScale();
    }

    @Override
    public Rectangle getBoundsAbs() {
        return Rectangle.EMPTY;
    }

    @Override
    public Point getCaretPos() {
        return Point.TOP_LEFT;
    }
}
