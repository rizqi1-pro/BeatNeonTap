package model;

import java.awt.Color;
import java.awt.Graphics2D;

public abstract class HitObject {
    protected int x, y;
    protected int radius;
    protected long hitTimeMs;
    protected long approachTimeMs;
    protected int number;
    protected Color color;
    protected boolean hit = false;
    protected boolean missed = false;

    public HitObject(int x, int y, int radius, long hitTimeMs, long approachTimeMs, int number, Color color) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.hitTimeMs = hitTimeMs;
        this.approachTimeMs = approachTimeMs;
        this.number = number;
        this.color = color;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public long getHitTimeMs() { return hitTimeMs; }
    public boolean isHit() { return hit; }
    public void setHit(boolean hit) { this.hit = hit; }
    public boolean isMissed() { return missed; }
    public void setMissed(boolean missed) { this.missed = missed; }

    public boolean contains(int mx, int my) {
        return Math.hypot(mx - x, my - y) <= radius + 10;
    }

    public boolean isVisible(long currentTimeMs) {
        return !hit && !missed && currentTimeMs >= (hitTimeMs - approachTimeMs) && currentTimeMs <= (hitTimeMs + 220);
    }

    public abstract void draw(Graphics2D g2, long currentTimeMs);
    public abstract int getScoreMultiplier();
    public abstract boolean isBonus();
}