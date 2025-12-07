package client;

import model.AbstractShape;
import model.FreehandShape;
import model.LineShape;
import model.RectShape;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class CanvasPanel extends JPanel {
    public enum Tool { FREEHAND, LINE, RECT }
    private client.WhiteboardFrame parent;
    private List<AbstractShape> shapes = new ArrayList<>();
    private FreehandShape currentFreehand;
    private Color currentColor = Color.BLACK;
    private float strokeWidth = 3.0f;

    // For LINE and RECT
    private Point startPoint;
    private Point currentPoint;
    private Tool currentTool = Tool.FREEHAND;

    private BufferedImage offscreen;

    public CanvasPanel(client.WhiteboardFrame parent) {
        this.parent = parent;
        setBackground(Color.WHITE);
        setDoubleBuffered(true);

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                startPoint = e.getPoint();
                currentPoint = startPoint;
                if (currentTool == Tool.FREEHAND) {
                    currentFreehand = new FreehandShape(currentColor, strokeWidth);
                    currentFreehand.addPoint(e.getPoint());
                    shapes.add(currentFreehand);
                }
                repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                currentPoint = e.getPoint();
                if (currentTool == Tool.FREEHAND) {
                    if (currentFreehand != null) {
                        currentFreehand.addPoint(e.getPoint());
                    }
                }
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                Point end = e.getPoint();
                if (currentTool == Tool.FREEHAND) {
                    if (currentFreehand != null) {
                        currentFreehand.addPoint(end);
                        parent.sendAddShape(currentFreehand);
                        currentFreehand = null;
                    }
                } else if (currentTool == Tool.LINE) {
                    LineShape line = new LineShape(startPoint.x, startPoint.y, end.x, end.y, currentColor, strokeWidth);
                    shapes.add(line);
                    parent.sendAddShape(line);
                } else if (currentTool == Tool.RECT) {
                    int w = end.x - startPoint.x;
                    int h = end.y - startPoint.y;
                    RectShape rect = new RectShape(startPoint.x, startPoint.y, w, h, currentColor, strokeWidth, false);
                    shapes.add(rect);
                    parent.sendAddShape(rect);
                }
                startPoint = null;
                currentPoint = null;
                repaint();
            }
        };

        addMouseListener(ma);
        addMouseMotionListener(ma);

        // keyboard shortcut to save image
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ctrl S"), "saveImage");
        getActionMap().put("saveImage", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveImage();
            }
        });
    }

    // tool setter
    public void setTool(Tool t) { this.currentTool = t; }

    public Color getCurrentColor() { return currentColor; }
    public void setCurrentColor(Color c) { currentColor = c; }
    public void setStrokeWidth(int w) { strokeWidth = w; }

    // methods used by incoming events
    public void setShapes(List<AbstractShape> shapesFromServer) {
        shapes = new ArrayList<>();
        if (shapesFromServer != null) shapes.addAll(shapesFromServer);
        repaint();
    }

    public void addRemoteShape(AbstractShape s) {
        shapes.add(s);
        repaint();
    }

    public void clearRemote() {
        shapes.clear();
        repaint();
    }

    public void clearLocal() {
        shapes.clear();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        ensureOffscreen();
        Graphics2D g2 = (Graphics2D) g;
        // Rendering quality
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // draw existing shapes
        for (AbstractShape s : shapes) s.draw(g2);

        // draw preview for LINE or RECT during drag
        if (startPoint != null && currentPoint != null && currentTool != Tool.FREEHAND) {
            Stroke oldStroke = g2.getStroke();
            Color oldC = g2.getColor();
            g2.setColor(currentColor);
            g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (currentTool == Tool.LINE) {
                g2.drawLine(startPoint.x, startPoint.y, currentPoint.x, currentPoint.y);
            } else if (currentTool == Tool.RECT) {
                int rx = Math.min(startPoint.x, currentPoint.x);
                int ry = Math.min(startPoint.y, currentPoint.y);
                int rw = Math.abs(currentPoint.x - startPoint.x);
                int rh = Math.abs(currentPoint.y - startPoint.y);
                g2.drawRect(rx, ry, rw, rh);
            }
            g2.setStroke(oldStroke);
            g2.setColor(oldC);
        }
    }

    private void ensureOffscreen() {
        if (offscreen == null || offscreen.getWidth() != getWidth() || offscreen.getHeight() != getHeight()) {
            if (getWidth() > 0 && getHeight() > 0) {
                offscreen = new BufferedImage(Math.max(1,getWidth()), Math.max(1,getHeight()), BufferedImage.TYPE_INT_ARGB);
            }
        }
    }

    private void saveImage() {
        try {
            BufferedImage img = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            paint(g);
            g.dispose();
            javax.imageio.ImageIO.write(img, "png", new java.io.File("whiteboard_snapshot.png"));
            JOptionPane.showMessageDialog(this, "Saved whiteboard_snapshot.png");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Save failed: " + e.getMessage());
        }
    }
}
