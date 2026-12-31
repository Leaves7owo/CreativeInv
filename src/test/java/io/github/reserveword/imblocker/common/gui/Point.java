package io.github.reserveword.imblocker.common.gui;

public class Point {
    public static final Point TOP_LEFT = new Point(0, 0);

    private final int x;
    private final int y;

    public Point(double scaleFactor, double x, double y) {
        this((int) (scaleFactor * x), (int) (scaleFactor * y));
    }

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int x() {
        return this.x;
    }

    public int y() {
        return this.y;
    }
}
