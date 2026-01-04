package fill;

import model.Point;
import raster.Raster;

import java.awt.*;
import java.util.Stack;

public class SeedFill implements Filler {

    private final Raster raster;
    private final int seedX, seedY, color;
    private final PatternFill pattern;

    public SeedFill(Raster raster, int seedX, int seedY, int color) {
        this.raster = raster;
        this.seedX = seedX;
        this.seedY = seedY;
        this.color = color;
        this.pattern = new CheckerboardPattern(color, Color.WHITE.getRGB(), 10);
    }

    @Override
    public void fill() {
        int originalColor = raster.getPixel(seedX, seedY);

        if (pattern == null && originalColor == color) {
            return;
        }

        Stack<Point> stack = new Stack<>();
        stack.push(new Point(seedX, seedY));

        while (!stack.isEmpty()) {
            Point p = stack.pop();

            int pointColor = raster.getPixel(p.getX(), p.getY());

            // Already filled or a boundary
            if (pointColor != originalColor) continue;

            int fillColor = pattern != null ? pattern.paint(p.getX(), p.getY()) : color;
            raster.setPixel(p.getX(), p.getY(), fillColor);

            Point p1 = new Point(p.getX() - 1, p.getY());
            if (raster.getPixel(p1.getX(), p1.getY()) == originalColor) {
                stack.push(p1);
            }

            Point p2 = new Point(p.getX() + 1, p.getY());
            if (raster.getPixel(p2.getX(), p2.getY()) == originalColor) {
                stack.push(p2);
            }

            Point p3 = new Point(p.getX(), p.getY() - 1);
            if (raster.getPixel(p3.getX(), p3.getY()) == originalColor) {
                stack.push(p3);
            }

            Point p4 = new Point(p.getX(), p.getY() + 1);
            if (raster.getPixel(p4.getX(), p4.getY()) == originalColor) {
                stack.push(p4);
            }
        }
    }
}
