package clip;

import model.Point;
import model.Polygon;

import java.util.ArrayList;
import java.util.List;

public class PolygonClipper {
    private final Polygon clipPolygon;

    public PolygonClipper(Polygon clipPolygon) {
        this.clipPolygon = clipPolygon;
    }

    public Polygon clip(Polygon subject) {
        if (subject.getSize() == 0 || clipPolygon.getSize() < 3) {
            return new Polygon();
        }

        List<Point> points = new ArrayList<>();
        for (int i = 0; i < subject.getSize(); i++) {
            points.add(subject.getPoint(i));
        }

        for (int i = 0; i < clipPolygon.getSize(); i++) {
            if (points.isEmpty()) break;

            Point edgeP1 = clipPolygon.getPoint(i);
            Point edgeP2 = clipPolygon.getPoint((i + 1) % clipPolygon.getSize());

            points = clipAgainstEdge(points, edgeP1, edgeP2);
        }

        Polygon result = new Polygon();
        for (Point p : points) {
            result.addPoint(p);
        }
        return result;
    }

    private List<Point> clipAgainstEdge(List<Point> points, Point edgeP1, Point edgeP2) {
        List<Point> result = new ArrayList<>();

        for (int i = 0; i < points.size(); i++) {
            Point curr = points.get(i);
            Point prev = points.get((i - 1 + points.size()) % points.size());

            boolean currInside = isInside(curr, edgeP1, edgeP2);
            boolean prevInside = isInside(prev, edgeP1, edgeP2);

            if (prevInside && currInside) {
                result.add(curr);
            } else if (!prevInside && currInside) {
                Point intersection = lineIntersection(prev, curr, edgeP1, edgeP2);
                if (intersection != null) result.add(intersection);
                result.add(curr);
            } else if (prevInside) {
                Point intersection = lineIntersection(prev, curr, edgeP1, edgeP2);
                if (intersection != null) result.add(intersection);
            }
        }

        return result;
    }

    private boolean isInside(Point p, Point edgeP1, Point edgeP2) {
        return (edgeP2.getX() - edgeP1.getX()) * (p.getY() - edgeP1.getY()) -
                (edgeP2.getY() - edgeP1.getY()) * (p.getX() - edgeP1.getX()) >= 0;
    }

    private Point lineIntersection(Point a1, Point a2, Point b1, Point b2) {
        double dx1 = a2.getX() - a1.getX();
        double dy1 = a2.getY() - a1.getY();
        double dx2 = b2.getX() - b1.getX();
        double dy2 = b2.getY() - b1.getY();

        double denom = dx1 * dy2 - dy1 * dx2;
        if (Math.abs(denom) < 0.0001) return null;

        double t = ((b1.getX() - a1.getX()) * dy2 - (b1.getY() - a1.getY()) * dx2) / denom;

        int x = (int) Math.round(a1.getX() + t * dx1);
        int y = (int) Math.round(a1.getY() + t * dy1);

        return new Point(x, y, a1.getColor(), a1.isInterpolate());
    }
}