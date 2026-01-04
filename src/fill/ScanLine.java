package fill;

import model.Point;
import model.Polygon;
import raster.Raster;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ScanLine implements Filler {
    private final Raster raster;
    private final Polygon polygon;
    private final int color;

    public ScanLine(Raster raster, Polygon polygon, int color) {
        this.raster = raster;
        this.polygon = polygon;
        this.color = color;
    }

    @Override
    public void fill() {
        if (polygon.getSize() < 3) {
            return;
        }

        int minY = 0;
        int maxY = raster.getHeight();

        for (int i = 0; i < polygon.getSize(); i++) {
            Point p = polygon.getPoint(i);
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }

        for (int y = minY; y <= maxY; y++) {
            List<Integer> intersections = new ArrayList<>();

            for (int i = 0; i < polygon.getSize(); i++) {
                Point p1 = polygon.getPoint(i);
                Point p2 = polygon.getPoint((i + 1) % polygon.getSize());

                if ((p1.getY() <= y && p2.getY() > y) || (p2.getY() <= y && p1.getY() > y)) {
                    double t = (double) (y - p1.getY()) / (p2.getY() - p1.getY());
                    int x = (int) Math.round(p1.getX() + t * (p2.getX() - p1.getX()));
                    intersections.add(x);
                }
            }

            Collections.sort(intersections);

            for (int i = 0; i < intersections.size() - 1; i += 2) {
                int x1 = intersections.get(i);
                int x2 = intersections.get(i + 1);

                for (int x = x1; x <= x2; x++) {
                    if (x >= 0 && x < raster.getWidth() && y >= 0 && y < raster.getHeight()) {
                        raster.setPixel(x, y, color);
                    }
                }
            }
        }
    }
}
