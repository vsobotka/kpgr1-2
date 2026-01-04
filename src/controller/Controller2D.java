package controller;

import clip.PolygonClipper;
import fill.ScanLine;
import fill.SeedFill;
import model.Point;
import model.Polygon;
import model.Rectangle;
import rasterize.FilledLineRasterizer;
import rasterize.LineRasterizer;
import rasterize.PolygonRasterizer;
import view.Panel;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class Controller2D {
    private final Panel panel;
    private final int[] colors = {
            0x00FFFF,  // Cyan
            0xFF6600,  // Vivid Orange
            0xFF00FF,  // Magenta
            0xCCFF00,  // Electric Lime
            0xFF1493   // Deep Pink
    };
    private Polygon clipPolygon;
    private Polygon polygon;
    private Rectangle rectangle;
    private int colorIndex = 0;
    private int color = colors[colorIndex];
    private boolean snap = false;
    private boolean interpolate = false;
    private Mode mode = Mode.DRAW_POLYGON;
    private int highlightedPointIndex = -1;
    private Point previewPoint = null;
    private int previewLineIndex = -1;
    private boolean showClipPolygon = true;
    private boolean scanLineFillActive = false;
    private int scanLineFillColor = 0;

    public Controller2D(Panel panel) {
        this.panel = panel;
        this.polygon = new Polygon();
        this.rectangle = new Rectangle();
        this.clipPolygon = createDefaultClipPolygon();

        initListeners();
        drawScene();
    }

    private Polygon createDefaultClipPolygon() {
        Polygon clip = new Polygon();

        clip.addPoint(new Point(400, 150, 0xFF0000, false));   // Top
        clip.addPoint(new Point(543, 254, 0xFF0000, false));   // Right-top
        clip.addPoint(new Point(492, 421, 0xFF0000, false));   // Right-bottom
        clip.addPoint(new Point(308, 421, 0xFF0000, false));   // Left-bottom
        clip.addPoint(new Point(257, 254, 0xFF0000, false));   // Left-top

        return clip;
    }

    private void initListeners() {
        panel.addKeyListener(new KeyListener() {
            @Override
            public void keyTyped(KeyEvent e) {
            }

            @Override
            public void keyPressed(KeyEvent e) {
            }

            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_C) {
                    clearAll();
                } else if (e.getKeyCode() == KeyEvent.VK_R) {
                    colorIndex = (colorIndex + 1) % colors.length;
                    color = colors[colorIndex];
                    if (mode == Mode.EDIT && highlightedPointIndex >= 0) {
                        Point oldPoint = polygon.getPoint(highlightedPointIndex);
                        polygon.setPoint(new Point(oldPoint.getX(), oldPoint.getY(), color, oldPoint.isInterpolate()), highlightedPointIndex);
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_SHIFT) {
                    if (mode == Mode.EDIT || mode == Mode.FILL) return;

                    snap = !snap;
                } else if (e.getKeyCode() == KeyEvent.VK_I) {
                    if (mode == Mode.FILL) return;

                    interpolate = !interpolate;
                    if (mode == Mode.EDIT && highlightedPointIndex >= 0) {
                        Point oldPoint = polygon.getPoint(highlightedPointIndex);
                        polygon.setPoint(new Point(oldPoint.getX(), oldPoint.getY(), oldPoint.getColor(), interpolate), highlightedPointIndex);
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_E) {
                    mode = (mode == Mode.EDIT) ? Mode.DRAW_POLYGON : Mode.EDIT;
                } else if (e.getKeyCode() == KeyEvent.VK_X) {
                    if (mode != Mode.EDIT || highlightedPointIndex == -1) return;

                    if (polygon.getSize() <= 2) {
                        clearHighlightedPoint();
                        polygon = new Polygon();
                    } else {
                        polygon.removePoint(highlightedPointIndex);
                        clearHighlightedPoint();
                    }
                } else if (e.getKeyCode() == KeyEvent.VK_F) {
                    mode = (mode == Mode.FILL) ? Mode.DRAW_POLYGON : Mode.FILL;
                } else if (e.getKeyCode() == KeyEvent.VK_D) {
                    mode = (mode == Mode.DRAW_RECTANGLE) ? Mode.DRAW_POLYGON : Mode.DRAW_RECTANGLE;
                } else if (e.getKeyCode() == KeyEvent.VK_P) {
                    performClipping();
                } else if (e.getKeyCode() == KeyEvent.VK_S) {
                    performScanLineFill();
                } else if (e.getKeyCode() == KeyEvent.VK_V) {
                    showClipPolygon = !showClipPolygon;
                }

                drawScene();
            }
        });

        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                switch (mode) {
                    case EDIT:
                        if (previewPoint != null) {
                            polygon.insertPoint(previewPoint, previewLineIndex + 1);
                            clearHighlightedPoint();
                            clearPreviewPoint();
                            checkPointProximity(e.getX(), e.getY());
                            drawScene();
                        }
                        break;

                    case DRAW_RECTANGLE:
                        if (rectangle.isComplete()) return;

                        if (rectangle.getPoint1() != null) {
                            rectangle.setComplete(true);
                        } else {
                            rectangle.setPoint1(new Point(e.getX(), e.getY(), color, interpolate));
                        }
                        drawScene();
                        break;

                    case FILL:
                        SeedFill fill = new SeedFill(panel.getRaster(), e.getX(), e.getY(), color);
                        fill.fill();
                        panel.repaint();
                        break;

                    case DRAW_POLYGON:
                        if (polygon.getSize() == 0) {
                            Point currentPoint = new Point(e.getX(), e.getY(), color, interpolate);
                            polygon.addPoint(currentPoint);
                            polygon.addPoint(currentPoint);
                        } else {
                            Point previousPoint = polygon.getPoint(polygon.getSize() - 1);
                            polygon.addPoint(createPointWithAdjustedPosition(previousPoint.getX(), previousPoint.getY(), e.getX(), e.getY()));
                        }
                        drawScene();
                        break;
                }
            }
        });

        panel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                switch (mode) {
                    case FILL:
                        return;

                    case EDIT:
                        if (highlightedPointIndex >= 0) {
                            Point previousPoint = polygon.getPoint(highlightedPointIndex);
                            polygon.setPoint(new Point(e.getX(), e.getY(), previousPoint.getColor(), previousPoint.isInterpolate()), highlightedPointIndex);
                        }
                        drawScene();
                        break;

                    case DRAW_RECTANGLE:
                        if (rectangle.isComplete()) return;

                        rectangle.setPoint2(new Point(e.getX(), e.getY(), color, interpolate));
                        drawScene();
                        break;

                    case DRAW_POLYGON:
                        if (snap) {
                            Point previousPoint = polygon.getPoint(polygon.getSize() - 2);
                            polygon.replaceLastPoint(createPointWithAdjustedPosition(previousPoint.getX(), previousPoint.getY(), e.getX(), e.getY()));
                        } else {
                            polygon.replaceLastPoint(new Point(e.getX(), e.getY(), color, interpolate));
                        }
                        drawScene();
                        break;
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                switch (mode) {
                    case DRAW_RECTANGLE:
                        if (rectangle.isComplete() || rectangle.getPoint1() == null) return;

                        rectangle.setHeight(e.getY() - rectangle.getPoint1().getY());
                        System.out.println(rectangle.getHeight());
                        drawScene();
                        break;

                    case EDIT:
                        if (checkPointProximity(e.getX(), e.getY())) return;

                        clearPreviewPoint();

                        for (int i = 0; i < polygon.getSize(); i++) {
                            Point p1 = polygon.getPoint(i);
                            Point p2 = polygon.getPoint(i + 1 == polygon.getSize() ? 0 : i + 1);

                            int steps = Math.max(Math.abs(p2.getX() - p1.getX()), Math.abs(p2.getY() - p1.getY()));

                            for (int step = 0; step <= steps; step++) {
                                int px = p1.getX() + (p2.getX() - p1.getX()) * step / steps;
                                int py = p1.getY() + (p2.getY() - p1.getY()) * step / steps;

                                if (Math.abs(px - e.getX()) < 10 && Math.abs(py - e.getY()) < 10) {
                                    previewPoint = new Point(px, py, color, interpolate);
                                    previewLineIndex = i;
                                    clearHighlightedPoint();
                                    break;
                                }
                            }

                            if (previewPoint != null) break;
                        }

                        drawScene();
                        break;
                }
            }
        });
    }

    private void drawScene() {
        panel.getRaster().clear();

        LineRasterizer lineRasterizer = new FilledLineRasterizer(panel.getRaster());
        PolygonRasterizer polygonRasterizer = new PolygonRasterizer(lineRasterizer);

        if (showClipPolygon) {
            polygonRasterizer.rasterize(clipPolygon);
        }

        polygonRasterizer.rasterize(polygon);
        polygonRasterizer.rasterize(rectangle.getPolygon());

        // Re-apply scan-line fill if active
        if (scanLineFillActive && polygon.getSize() >= 3) {
            ScanLine scanLine = new ScanLine(panel.getRaster(), polygon, scanLineFillColor);
            scanLine.fill();
        }

        renderUI();

        panel.repaint();
    }

    private void renderUI() {
        Graphics g = panel.getRaster().getImage().getGraphics();
        g.setColor(Color.WHITE);

        g.drawString("Polygon size: " + polygon.getSize(), 10, 20);
        g.drawString("Rectangle size: " + rectangle.getPolygon().getSize(), 10, 40);
        g.drawString("[C] Clear", 10, 60);

        g.setColor(new Color(color));
        g.drawString("[R] Color", 10, 80);
        g.setColor(Color.WHITE);

        if (interpolate) {
            g.setColor(new Color(colors[0]));
            g.drawString("[I] Interpolate ON", 10, 100);
            g.setColor(Color.WHITE);
        } else {
            g.drawString("[I] Interpolate OFF", 10, 100);
        }

        if (mode == Mode.EDIT) {
            g.setColor(new Color(colors[0]));
            g.drawString("[E] Edit mode ON", 10, 120);
            g.setColor(Color.WHITE);
        } else {
            g.drawString("[E] Edit mode OFF", 10, 120);
        }

        if (mode == Mode.DRAW_POLYGON) {
            if (snap) {
                g.setColor(new Color(colors[0]));
                g.drawString("[SHIFT] Snap ON", 10, 140);
                g.setColor(Color.WHITE);
            } else {
                g.drawString("[SHIFT] Snap OFF", 10, 140);
            }
        }

        if (mode == Mode.EDIT) {
            g.drawString("[X] Remove highlighted point", 10, 140);
        }

        if (mode == Mode.FILL) {
            g.setColor(new Color(colors[0]));
            g.drawString("[F] Fill mode ON", 10, 160);
            g.setColor(Color.WHITE);
        } else {
            g.drawString("[F] Fill mode OFF", 10, 160);
        }

        if (mode == Mode.DRAW_RECTANGLE) {
            g.setColor(new Color(colors[0]));
            g.drawString("[D] Draw rectangle ON", 10, 180);
            g.setColor(Color.WHITE);
        } else {
            g.drawString("[D] Draw rectangle OFF", 10, 180);
        }

        g.drawString("[P] Clip polygon", 10, 200);
        g.drawString("[S] Scan-line fill", 10, 220);

        if (showClipPolygon) {
            g.setColor(new Color(colors[0]));
            g.drawString("[V] Show clip polygon ON", 10, 240);
            g.setColor(Color.WHITE);
        } else {
            g.drawString("[V] Show clip polygon OFF", 10, 240);
        }

        if (mode == Mode.EDIT && highlightedPointIndex >= 0) {
            g.setColor(Color.RED);
            g.drawRect(polygon.getPoint(highlightedPointIndex).getX() - 5, polygon.getPoint(highlightedPointIndex).getY() - 5, 10, 10);
        }

        if (mode == Mode.EDIT && previewPoint != null) {
            g.setColor(Color.YELLOW);
            g.fillOval(previewPoint.getX() - 5, previewPoint.getY() - 5, 10, 10);
        }

        g.dispose();
    }

    private Point createPointWithAdjustedPosition(int prevX, int prevY, int x, int y) {
        if (!snap) {
            return new Point(x, y, color, interpolate);
        }

        int dX = Math.abs(x - prevX);
        int dY = Math.abs(y - prevY);

        if (dX > dY * 2) {
            // dx is significantly higher than dy, horizontal
            return new Point(x, prevY, color, interpolate);
        } else if (dY > dX * 2) {
            // dy is significantly higher than dx, vertical
            return new Point(prevX, y, color, interpolate);
        } else {
            // diagonal, insignificant difference
            int distance = Math.max(dX, dY);
            int signX = x > prevX ? 1 : -1;
            int signY = y > prevY ? 1 : -1;
            return new Point(prevX + signX * distance, prevY + signY * distance, color, interpolate);
        }
    }

    private boolean checkPointProximity(int x, int y) {
        for (int i = 0; i < polygon.getSize(); i++) {
            Point point = polygon.getPoint(i);
            int dx = Math.abs(point.getX() - x);
            int dy = Math.abs(point.getY() - y);

            if (dx < 10 && dy < 10) {
                highlightedPointIndex = i;
                interpolate = point.isInterpolate();
                color = point.getColor();
                clearPreviewPoint();
                drawScene();
                return true;
            }
        }

        return false;
    }

    private void performClipping() {
        if (polygon.getSize() < 3) {
            return;
        }

        PolygonClipper clipper = new PolygonClipper(clipPolygon);
        polygon = clipper.clip(polygon);

        clearHighlightedPoint();
        clearPreviewPoint();
    }

    private void performScanLineFill() {
        if (polygon.getSize() < 3) {
            return;
        }

        scanLineFillActive = true;
        scanLineFillColor = color;
    }

    private void clearAll() {
        clearPolygon();
        clearRectangle();
        clearPreviewPoint();
        clearHighlightedPoint();
        clearClipPolygon();
        clearScanLineFill();
    }

    private void clearPreviewPoint() {
        previewPoint = null;
        previewLineIndex = -1;
    }

    private void clearHighlightedPoint() {
        highlightedPointIndex = -1;
    }

    private void clearPolygon() {
        polygon = new Polygon();
    }

    private void clearRectangle() {
        rectangle = new Rectangle();
    }

    private void clearClipPolygon() {
        clipPolygon = createDefaultClipPolygon();
    }

    private void clearScanLineFill() {
        scanLineFillActive = false;
        scanLineFillColor = 0;
    }

    private enum Mode {
        DRAW_POLYGON,
        EDIT,
        FILL,
        DRAW_RECTANGLE
    }
}
