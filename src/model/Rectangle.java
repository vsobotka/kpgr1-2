package model;

public class Rectangle extends Polygon {
    private Point p1;
    private Point p2;
    private int height;
    private boolean complete;

    public Rectangle() {
        super();
    }

    public Point getPoint1() {
        return p1;
    }

    public void setPoint1(Point p) {
        this.p1 = p;
    }

    public void setPoint2(Point p) {
        this.p2 = p;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public boolean isComplete() {
        return complete;
    }

    public void setComplete(boolean complete) {
        this.complete = complete;
    }

    public Polygon getPolygon() {
        Polygon polygon = new Polygon();

        if (p1 == null || p2 == null) return polygon;

        polygon.addPoint(p1);
        polygon.addPoint(p2);

        int dx = p2.getX() - p1.getX();
        int dy = p2.getY() - p1.getY();

        double length = Math.sqrt(dx * dx + dy * dy);

        double perpX = -dy / length;
        double perpY = dx / length;

        int offsetX = (int) Math.round(perpX * height);
        int offsetY = (int) Math.round(perpY * height);

        Point p3 = new Point(p2.getX() + offsetX, p2.getY() + offsetY, p2.getColor(), p2.isInterpolate());
        Point p4 = new Point(p1.getX() + offsetX, p1.getY() + offsetY, p1.getColor(), p1.isInterpolate());

        polygon.addPoint(p3);
        polygon.addPoint(p4);

        return polygon;
    }
}
