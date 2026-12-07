package model;

import java.awt.*;

public class HitCircle extends HitObject {
    public HitCircle(int x, int y, int radius, long hitTimeMs, long approachTimeMs, int number, Color color) {
        super(x, y, radius, hitTimeMs, approachTimeMs, number, color);
    }

    @Override
    public void draw(Graphics2D g2, long currentTimeMs) {
        long timeLeft = hitTimeMs - currentTimeMs;
        float progress = Math.max(0f, Math.min(1f, (float) timeLeft / approachTimeMs));

        // Animasi fade-in halus saat baru muncul
        float fade = Math.min(1f, (1f - progress) * 4f);
        if (fade <= 0.02f) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));

        // 1. Efek Neon Outer Glow berlapis
        for (int i = 3; i >= 1; i--) {
            g.setStroke(new BasicStroke(i * 5f));
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 35));
            g.drawOval(x - radius, y - radius, radius * 2, radius * 2);
        }

        // 2. Isi lingkaran gelap-neon agar kontras
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 110));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);

        // 3. Ring inti putih terang (efek tabung neon)
        g.setStroke(new BasicStroke(3.5f));
        g.setColor(Color.WHITE);
        g.drawOval(x - radius, y - radius, radius * 2, radius * 2);

        // 4. Approach Circle menyala yang mengecil halus
        int approachRadius = radius + (int) (radius * 1.7f * progress);
        g.setStroke(new BasicStroke(7f));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2);

        g.setStroke(new BasicStroke(2.5f));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 240));
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2);

        // 5. Nomor urut di tengah
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.setColor(Color.WHITE);
        String text = String.valueOf(number);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x - fm.stringWidth(text) / 2, y + fm.getAscent() / 2 - 3);

        g.dispose();
    }

    @Override
    public int getScoreMultiplier() { return 1; }

    @Override
    public boolean isBonus() { return false; }
}