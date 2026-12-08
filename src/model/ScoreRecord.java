/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan kelas model (POJO) ScoreRecord
 * untuk menampung data skor pemain yang terhubung dengan database MySQL.
 */
package model;

public class ScoreRecord { // Kelas model untuk satu baris data skor leaderboard
    private int id; // ID unik rekaman skor (auto-increment dari database)
    private String playerName; // Nama pemain
    private int songId; // ID lagu yang dimainkan
    private String songTitle; // Judul lagu
    private String difficulty; // Tingkat kesulitan lagu
    private int score; // Total skor akhir
    private int maxCombo; // Kombo tertinggi yang dicapai
    private double accuracy; // Persentase akurasi pemain
    private String grade; // Peringkat/grade akhir (misal S, A, B, C)

    // Konstruktor untuk mengisi seluruh data hasil permainan
    public ScoreRecord(String playerName, int songId, String songTitle, String difficulty, int score, int maxCombo, double accuracy, String grade) {
        this.playerName = playerName; // Set nama pemain
        this.songId = songId; // Set ID lagu
        this.songTitle = songTitle; // Set judul lagu
        this.difficulty = difficulty; // Set tingkat kesulitan
        this.score = score; // Set skor akhir
        this.maxCombo = maxCombo; // Set kombo maksimal
        this.accuracy = accuracy; // Set akurasi
        this.grade = grade; // Set grade
    }

    public int getId() { return id; } // Mengambil ID rekaman
    public void setId(int id) { this.id = id; } // Mengatur ID rekaman dari database
    public String getPlayerName() { return playerName; } // Mengambil nama pemain
    public int getSongId() { return songId; } // Mengambil ID lagu
    public String getSongTitle() { return songTitle; } // Mengambil judul lagu
    public String getDifficulty() { return difficulty; } // Mengambil tingkat kesulitan
    public int getScore() { return score; } // Mengambil total skor
    public int getMaxCombo() { return maxCombo; } // Mengambil kombo tertinggi
    public double getAccuracy() { return accuracy; } // Mengambil nilai akurasi
    public String getGrade() { return grade; } // Mengambil grade akhir
}