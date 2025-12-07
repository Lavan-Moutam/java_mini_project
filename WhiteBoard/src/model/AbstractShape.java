package model;

import java.awt.*;
import java.io.Serializable;
import java.util.UUID;

public abstract class AbstractShape implements Serializable {
    private static final long serialVersionUID = 1L;
    protected UUID id = UUID.randomUUID();
    protected Color color = Color.BLACK;
    protected float stroke = 2.0f;

    public AbstractShape() {}
    public java.util.UUID getId() { return id; }
    public Color getColor() { return color; }
    public void setColor(Color c) { color = c; }
    public float getStroke() { return stroke; }
    public void setStroke(float s) { stroke = s; }

    public abstract void draw(Graphics2D g);
}
