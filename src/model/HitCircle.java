/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam implementasi subclass HitCircle,
 * termasuk rendering efek glow neon, animasi approach circle, dan indikator zona perfect.
 */
package model;

import java.awt.*; // Import seluruh kelas grafis AWT (Color, Graphics2D, Font, dll.)

public class HitCircle extends HitObject implements Scoreable { // Subclass HitObject yang mengimplementasikan Scoreable
    // Konstruktor yang meneruskan semua parameter ke kelas induk HitObject
    public HitCircle(int x, int y, int radius, long hitTimeMs, long approachTimeMs, int number, Color color) {
        super(x, y, radius, hitTimeMs, approachTimeMs, number, color); // Panggil konstruktor induk
    }

    @Override // Mengimplementasikan method draw dari HitObject
    public void draw(Graphics2D g2, long currentTimeMs) {
        long timeLeft = hitTimeMs - currentTimeMs; // Hitung sisa waktu menuju momen klik sempurna
        float progress = Math.max(0f, Math.min(1f, (float) timeLeft / approachTimeMs)); // Normalisasi progres cincin (1.0 ke 0.0)

        float fade = Math.min(1f, (1f - progress) * 4f); // Hitung nilai transparansi untuk efek fade-in
        if (fade <= 0.02f) return; // Jangan digambar jika masih hampir tak terlihat

        Graphics2D g = (Graphics2D) g2.create(); // Salin objek Graphics2D agar pengaturan tidak memengaruhi objek lain
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade)); // Terapkan transparansi fade

        for (int i = 3; i >= 1; i--) { // Loop 3 lapis untuk efek cahaya neon (glow)
            g.setStroke(new BasicStroke(i * 5f)); // Atur ketebalan garis glow bertingkat
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 35)); // Warna glow semi-transparan
            g.drawOval(x - radius, y - radius, radius * 2, radius * 2); // Gambar lingkaran glow
        }

        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 110)); // Warna isi lingkaran utama
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2); // Gambar isi lingkaran

        g.setStroke(new BasicStroke(3.5f)); // Ketebalan garis tepi utama
        g.setColor(Color.WHITE); // Warna garis tepi putih
        g.drawOval(x - radius, y - radius, radius * 2, radius * 2); // Gambar garis tepi lingkaran

        // Cincin luar menyala putih terang saat masuk zona 300 (±120ms)
        boolean inPerfectZone = Math.abs(timeLeft) <= 120; // Cek apakah masuk zona skor sempurna
        int approachRadius = radius + (int) (radius * 1.7f * progress); // Hitung jari-jari cincin luar yang mengecil

        g.setStroke(new BasicStroke(inPerfectZone ? 9f : 7f)); // Ketebalan glow cincin luar
        g.setColor(inPerfectZone
                ? new Color(255, 255, 255, 130) // Glow putih saat zona perfect
                : new Color(color.getRed(), color.getGreen(), color.getBlue(), 55)); // Glow sesuai warna tema
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2); // Gambar glow cincin luar

        g.setStroke(new BasicStroke(inPerfectZone ? 4f : 2.5f)); // Ketebalan garis inti cincin luar
        g.setColor(inPerfectZone
                ? Color.WHITE // Warna putih solid saat zona perfect
                : new Color(color.getRed(), color.getGreen(), color.getBlue(), 240)); // Warna cincin normal
        g.drawOval(x - approachRadius, y - approachRadius, approachRadius * 2, approachRadius * 2); // Gambar garis inti cincin luar

        g.setFont(new Font("SansSerif", Font.BOLD, 24)); // Atur font tebal ukuran 24 untuk nomor
        g.setColor(Color.WHITE); // Warna teks nomor putih
        String text = String.valueOf(number); // Ubah nomor urut menjadi teks
        FontMetrics fm = g.getFontMetrics(); // Ambil ukuran metrik font untuk posisi tengah
        g.drawString(text, x - fm.stringWidth(text) / 2, y + fm.getAscent() / 2 - 3); // Gambar teks tepat di pusat lingkaran

        g.dispose(); // Bebaskan resource grafis sementara
    }

    @Override // Mengembalikan pengali skor normal (1x)
    public int getScoreMultiplier() { return 1; }

    @Override // Menandakan bukan lingkaran bonus
    public boolean isBonus() { return false; }
}