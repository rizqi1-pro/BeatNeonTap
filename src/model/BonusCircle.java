/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam implementasi subclass BonusCircle
 * dengan visual warna emas, label "2X", dan pengali skor ganda.
 */
package model;

import java.awt.*; // Import seluruh kelas grafis AWT

public class BonusCircle extends HitObject implements Scoreable { // Subclass HitObject khusus target bonus
    // Konstruktor yang menetapkan warna emas tetap (RGB 255, 215, 0)
    public BonusCircle(int x, int y, int radius, long hitTimeMs, long approachTimeMs, int number) {
        super(x, y, radius, hitTimeMs, approachTimeMs, number, new Color(255, 215, 0)); // Panggil konstruktor induk dengan warna emas
    }

    @Override // Mengimplementasikan method draw dari HitObject
    public void draw(Graphics2D g2, long currentTimeMs) {
        long timeLeft = hitTimeMs - currentTimeMs; // Hitung sisa waktu menuju waktu klik ideal
        float progress = Math.max(0f, Math.min(1f, (float) timeLeft / approachTimeMs)); // Normalisasi progres cincin (1.0 ke 0.0)

        float fade = Math.min(1f, (1f - progress) * 4f); // Hitung nilai transparansi fade-in
        if (fade <= 0.02f) return; // Lewati proses gambar jika terlalu transparan

        Graphics2D g = (Graphics2D) g2.create(); // Salin konteks Graphics2D sementara
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade)); // Terapkan transparansi fade

        for (int i = 3; i >= 1; i--) { // Loop 3 lapis untuk efek glow emas yang lebih tebal
            g.setStroke(new BasicStroke(i * 6f)); // Ketebalan garis glow bertingkat
            g.setColor(new Color(255, 200, 0, 45)); // Warna glow kuning emas transparan
            g.drawOval(x - radius, y - radius, radius * 2, radius * 2); // Gambar lingkaran glow
        }

        g.setColor(new Color(255, 215, 0, 175)); // Warna isi lingkaran emas
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2); // Gambar isi lingkaran

        g.setStroke(new BasicStroke(3.5f)); // Ketebalan garis tepi putih
        g.setColor(Color.WHITE); // Warna garis tepi putih
        g.drawOval(x - radius, y - radius, radius * 2, radius * 2); // Gambar garis tepi lingkaran

        // Cincin luar menyala putih terang saat masuk zona 300 (±120ms)
        boolean inPerfectZone = Math.abs(timeLeft) <= 120; // Cek apakah masuk zona skor sempurna
        int approachRadius = radius + (int) (radius * 1.7f * progress); // Hitung ukuran cincin luar yang mengecil

        g.setStroke(new BasicStroke(inPerfectZone ? 9f : 7f)); // Ketebalan glow cincin luar
        g.setColor(inPerfectZone
                ? new Color(255, 255, 255, 140) // Glow putih terang saat zona perfect
                : new Color(255, 230, 80, 60)); // Glow kuning emas normal
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2); // Gambar glow cincin luar

        g.setStroke(new BasicStroke(inPerfectZone ? 4.5f : 3f)); // Ketebalan garis inti cincin luar
        g.setColor(inPerfectZone ? Color.WHITE : new Color(255, 245, 140)); // Warna putih saat perfect, kuning terang saat normal
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2); // Gambar garis inti cincin luar

        g.setFont(new Font("SansSerif", Font.BOLD, 22)); // Atur font tebal ukuran 22 untuk label
        g.setColor(new Color(20, 15, 0)); // Warna teks gelap agar kontras dengan emas
        String text = "2X"; // Teks penanda pengali skor ganda
        FontMetrics fm = g.getFontMetrics(); // Ambil metrik font untuk perataan tengah
        g.drawString(text, x - fm.stringWidth(text) / 2, y + fm.getAscent() / 2 - 3); // Gambar teks "2X" di tengah lingkaran

        g.dispose(); // Bebaskan resource grafis sementara
    }

    @Override // Mengembalikan pengali skor ganda (2x)
    public int getScoreMultiplier() { return 2; }

    @Override // Menandakan objek ini adalah lingkaran bonus
    public boolean isBonus() { return true; }
}