/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan abstract class HitObject
 * sebagai kelas induk untuk posisi, waktu target, deteksi klik (hitbox), dan visibilitas.
 */
package model;

import java.awt.Color; // Import kelas Color untuk warna objek
import java.awt.Graphics2D; // Import kelas Graphics2D untuk menggambar objek 2D

public abstract class HitObject { // Kelas abstrak induk untuk semua objek lingkaran target
    protected int x, y; // Koordinat pusat lingkaran (x, y)
    protected int radius; // Jari-jari lingkaran
    protected long hitTimeMs; // Waktu tepat target harus diklik (dalam milidetik)
    protected long approachTimeMs; // Durasi animasi cincin mendekat sebelum waktu klik
    protected int number; // Nomor urutan lingkaran
    protected Color color; // Warna utama lingkaran
    protected boolean hit = false; // Status apakah lingkaran sudah berhasil diklik
    protected boolean missed = false; // Status apakah lingkaran terlewat (miss)

    // Konstruktor untuk menginisialisasi seluruh atribut objek target
    public HitObject(int x, int y, int radius, long hitTimeMs, long approachTimeMs, int number, Color color) {
        this.x = x; // Set koordinat x
        this.y = y; // Set koordinat y
        this.radius = radius; // Set jari-jari
        this.hitTimeMs = hitTimeMs; // Set waktu target klik
        this.approachTimeMs = approachTimeMs; // Set durasi approach circle
        this.number = number; // Set nomor urut
        this.color = color; // Set warna
    }

    public int getX() { return x; } // Mengembalikan posisi x
    public int getY() { return y; } // Mengembalikan posisi y
    public long getHitTimeMs() { return hitTimeMs; } // Mengembalikan waktu target klik
    public boolean isHit() { return hit; } // Mengecek status sudah di-hit
    public void setHit(boolean hit) { this.hit = hit; } // Mengubah status hit
    public boolean isMissed() { return missed; } // Mengecek status miss
    public void setMissed(boolean missed) { this.missed = missed; } // Mengubah status miss

    // Mengecek apakah posisi klik mouse (mx, my) berada di dalam area lingkaran (+10px toleransi)
    public boolean contains(int mx, int my) {
        return Math.hypot(mx - x, my - y) <= radius + 10; // Hitung jarak Euclidean ke pusat lingkaran
    }

    // Mengecek apakah objek sedang dalam rentang waktu tampil di layar
    public boolean isVisible(long currentTimeMs) {
        return !hit && !missed && currentTimeMs >= (hitTimeMs - approachTimeMs) && currentTimeMs <= (hitTimeMs + 220); // Tampil jika belum hit/miss dan masuk rentang waktu
    }

    public abstract void draw(Graphics2D g2, long currentTimeMs); // Method abstrak untuk menggambar objek
    public abstract int getScoreMultiplier(); // Method abstrak untuk pengali skor
    public abstract boolean isBonus(); // Method abstrak untuk status bonus
}