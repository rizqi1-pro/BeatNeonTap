package model;

import java.awt.*;

public class BonusCircle extends HitObject implements Scoreable {
    public BonusCircle(int x, int y, int radius, long hitTimeMs, long approachTimeMs, int number) {
        super(x, y, radius, hitTimeMs, approachTimeMs, number, new Color(255, 215, 0));
    }

    @Override
    public void draw(Graphics2D g2, long currentTimeMs) {
        long timeLeft = hitTimeMs - currentTimeMs;
        float progress = Math.max(0f, Math.min(1f, (float) timeLeft / approachTimeMs));

        float fade = Math.min(1f, (1f - progress) * 4f);
        if (fade <= 0.02f) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));

        for (int i = 3; i >= 1; i--) {
            g.setStroke(new BasicStroke(i * 6f));
            g.setColor(new Color(255, 200, 0, 45));
            g.drawOval(x - radius, y - radius, radius * 2, radius * 2);
        }

        g.setColor(new Color(255, 215, 0, 175));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);

        g.setStroke(new BasicStroke(3.5f));
        g.setColor(Color.WHITE);
        g.drawOval(x - radius, y - radius, radius * 2, radius * 2);

        // Cincin luar menyala putih terang saat masuk zona 300 (±120ms)
        boolean inPerfectZone = Math.abs(timeLeft) <= 120;
        int approachRadius = radius + (int) (radius * 1.7f * progress);

        g.setStroke(new BasicStroke(inPerfectZone ? 9f : 7f));
        g.setColor(inPerfectZone
                ? new Color(255, 255, 255, 140)
                : new Color(255, 230, 80, 60));
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2);

        g.setStroke(new BasicStroke(inPerfectZone ? 4.5f : 3f));
        g.setColor(inPerfectZone ? Color.WHITE : new Color(255, 245, 140));
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2);

        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(new Color(20, 15, 0));
        String text = "2X";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x - fm.stringWidth(text) / 2, y + fm.getAscent() / 2 - 3);

        g.dispose();
    }

    @Override
    public int getScoreMultiplier() { return 2; }

    @Override
    public boolean isBonus() { return true; }
}