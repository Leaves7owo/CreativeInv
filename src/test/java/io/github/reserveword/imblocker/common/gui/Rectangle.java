package io.github.reserveword.imblocker.common.gui;

public class Rectangle {
    public static final Rectangle EMPTY = new Rectangle(0, 0, 0, 0);

    private final int x;
    private final int y;
    private final int width;
    private final int height;

    public Rectangle(double scaleFactor, double x, double y, double width, double height) {
        this((int) (scaleFactor * x), (int) (scaleFactor * y),
                (int) (scaleFactor * width), (int) (scaleFactor * height));
    }

    public Rectangle(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public int x() {
        return this.x;
    }

    public int y() {
        return this.y;
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }
}
