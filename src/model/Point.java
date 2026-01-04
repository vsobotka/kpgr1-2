package model;

public class Point {
    private boolean interpolate;
    private int x, y, color;

    public Point(int x, int y) {
        this(x, y, 0, false);
    }

    public Point(int x, int y, int color, boolean interpolate) {
        this.x = x;
        this.y = y;
        this.color = color;
        this.interpolate = interpolate;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public boolean isInterpolate() {
        return interpolate;
    }

    public void setInterpolate(boolean interpolate) {
        this.interpolate = interpolate;
    }
}
