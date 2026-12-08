/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan model metadata lagu SongInfo
 * beserta daftar 10 lagu bawaan, BPM, warna tema, dan pola nada melodi.
 */
package model;

import java.awt.Color; // Import kelas Color untuk warna tema lagu

public class SongInfo { // Kelas model untuk menyimpan metadata setiap lagu
    public final int id; // ID unik lagu (1-10)
    public final String title; // Judul dan artis lagu
    public final String difficulty; // Tingkat kesulitan (EASY, NORMAL, HARD, INSANE)
    public final int bpm; // Tempo lagu (Beats Per Minute)
    public final int durationSec; // Durasi permainan dalam detik
    public final long offsetMs; // Jeda awal sinkronisasi beat (milidetik)
    public final Color themeColor; // Warna tema neon khusus lagu
    public final int[] melodyNotes; // Array nada MIDI untuk melodi/efek suara

    // Konstruktor untuk menginisialisasi seluruh metadata lagu yang bersifat tetap (final)
    public SongInfo(int id, String title, String difficulty, int bpm, int durationSec, long offsetMs, Color themeColor, int[] melodyNotes) {
        this.id = id; // Set ID lagu
        this.title = title; // Set judul lagu
        this.difficulty = difficulty; // Set tingkat kesulitan
        this.bpm = bpm; // Set BPM
        this.durationSec = durationSec; // Set durasi lagu
        this.offsetMs = offsetMs; // Set offset waktu
        this.themeColor = themeColor; // Set warna tema
        this.melodyNotes = melodyNotes; // Set array nada melodi
    }

    // Menghasilkan path file audio WAV berdasarkan ID lagu
    public String getWavPath() {
        return "audio/lagu" + id + ".wav"; // Contoh: "audio/lagu1.wav"
    }

    // Mengembalikan daftar lengkap 10 lagu yang tersedia di dalam game
    public static SongInfo[] getSongList() {
        return new SongInfo[] { // Inisialisasi array berisi 10 objek SongInfo
            new SongInfo(1,  "Alan Walker - Faded",          "EASY",   90,  40, 0, new Color(0, 230, 255),  new int[]{60, 64, 67, 72, 67, 64}), // Lagu 1 (Easy)
            new SongInfo(2,  "Marshmello - Alone",           "EASY",   100, 40, 0, new Color(50, 255, 150), new int[]{62, 65, 69, 74, 69, 65}), // Lagu 2 (Easy)
            new SongInfo(3,  "TheFatRat - Unity",            "NORMAL", 105, 45, 0, new Color(255, 100, 200),new int[]{64, 67, 71, 76, 71, 67}), // Lagu 3 (Normal)
            new SongInfo(4,  "YOASOBI - Idol",               "NORMAL", 116, 45, 0, new Color(255, 180, 0),  new int[]{60, 67, 64, 72, 69, 67}), // Lagu 4 (Normal)
            new SongInfo(5,  "Tobu - Candyland",             "NORMAL", 128, 45, 0, new Color(180, 100, 255),new int[]{65, 69, 72, 77, 72, 69}), // Lagu 5 (Normal)
            new SongInfo(6,  "Alan Walker - Spectre",        "HARD",   128, 48, 0, new Color(255, 80, 80),  new int[]{67, 71, 74, 79, 74, 71}), // Lagu 6 (Hard)
            new SongInfo(7,  "YOASOBI - Yoru ni Kakeru",     "HARD",   130, 48, 0, new Color(0, 255, 220),  new int[]{69, 72, 76, 81, 76, 72}), // Lagu 7 (Hard)
            new SongInfo(8,  "Kenshi Yonezu - Kick Back",    "HARD",   162, 50, 0, new Color(255, 220, 50), new int[]{60, 63, 67, 70, 72, 67}), // Lagu 8 (Hard)
            new SongInfo(9,  "Mrs. GREEN APPLE - Inferno",   "INSANE", 185, 50, 0, new Color(255, 50, 150), new int[]{64, 68, 71, 76, 79, 76}), // Lagu 9 (Insane)
            new SongInfo(10, "Vickeblanka - Black Catcher",  "INSANE", 190, 55, 0, new Color(255, 60, 30),  new int[]{62, 65, 69, 72, 74, 77})  // Lagu 10 (Insane)
        };
    }
}