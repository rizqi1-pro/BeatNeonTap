package model;

import java.awt.Color;

public class SongInfo {
    public final int id;
    public final String title;
    public final String difficulty;
    public final int bpm;
    public final int durationSec;
    public final long offsetMs;
    public final Color themeColor;
    public final int[] melodyNotes;

    public SongInfo(int id, String title, String difficulty, int bpm, int durationSec, long offsetMs, Color themeColor, int[] melodyNotes) {
        this.id = id;
        this.title = title;
        this.difficulty = difficulty;
        this.bpm = bpm;
        this.durationSec = durationSec;
        this.offsetMs = offsetMs;
        this.themeColor = themeColor;
        this.melodyNotes = melodyNotes;
    }

    public String getWavPath() {
        return "audio/lagu" + id + ".wav";
    }

    public static SongInfo[] getSongList() {
        return new SongInfo[] {
            new SongInfo(1,  "Alan Walker - Faded",          "EASY",   90,  40, 0, new Color(0, 230, 255),  new int[]{60, 64, 67, 72, 67, 64}),
            new SongInfo(2,  "Marshmello - Alone",           "EASY",   100, 40, 0, new Color(50, 255, 150), new int[]{62, 65, 69, 74, 69, 65}),
            new SongInfo(3,  "TheFatRat - Unity",            "NORMAL", 105, 45, 0, new Color(255, 100, 200),new int[]{64, 67, 71, 76, 71, 67}),
            new SongInfo(4,  "YOASOBI - Idol",               "NORMAL", 116, 45, 0, new Color(255, 180, 0),  new int[]{60, 67, 64, 72, 69, 67}),
            new SongInfo(5,  "Tobu - Candyland",             "NORMAL", 128, 45, 0, new Color(180, 100, 255),new int[]{65, 69, 72, 77, 72, 69}),
            new SongInfo(6,  "Alan Walker - Spectre",        "HARD",   128, 48, 0, new Color(255, 80, 80),  new int[]{67, 71, 74, 79, 74, 71}),
            new SongInfo(7,  "YOASOBI - Yoru ni Kakeru",     "HARD",   130, 48, 0, new Color(0, 255, 220),  new int[]{69, 72, 76, 81, 76, 72}),
            new SongInfo(8,  "Kenshi Yonezu - Kick Back",    "HARD",   162, 50, 0, new Color(255, 220, 50), new int[]{60, 63, 67, 70, 72, 67}),
            new SongInfo(9,  "Mrs. GREEN APPLE - Inferno",   "INSANE", 185, 50, 0, new Color(255, 50, 150), new int[]{64, 68, 71, 76, 79, 76}),
            new SongInfo(10, "Vickeblanka - Black Catcher",  "INSANE", 190, 55, 0, new Color(255, 60, 30),  new int[]{62, 65, 69, 72, 74, 77})
        };
    }
}