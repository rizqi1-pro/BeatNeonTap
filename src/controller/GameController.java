/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan kelas GameController
 * untuk manajemen data lagu, validasi nama, filter/sortir skor (Stream & Lambda),
 * ekspor CSV, serta eksekusi background thread (SwingWorker) untuk deteksi beat dan CRUD database.
 */
package controller;

import audio.BeatDetector; // Import kelas pendeteksi beat audio WAV
import dao.ScoreDAO; // Import DAO untuk operasi database skor
import exception.DatabaseOperationException; // Import custom exception error database
import exception.InvalidPlayerNameException; // Import custom exception validasi nama
import model.ScoreRecord; // Import model rekaman skor
import model.SongInfo; // Import model metadata lagu

import javax.swing.SwingWorker; // Import SwingWorker untuk proses background thread agar UI tidak freeze
import java.io.FileWriter; // Import FileWriter untuk menulis file teks
import java.io.IOException; // Import IOException untuk menangani error baca/tulis file
import java.io.PrintWriter; // Import PrintWriter untuk memformat penulisan teks ke CSV
import java.util.*; // Import koleksi Java (Map, List, ArrayList, Comparator, dll.)
import java.util.function.Consumer; // Import functional interface Consumer untuk callback hasil async
import java.util.stream.Collectors; // Import Collectors untuk mengumpulkan hasil Stream ke List

public class GameController { // Kelas pengontrol utama alur logika dan data game
    private final ScoreDAO scoreDAO = new ScoreDAO(); // Instansiasi objek DAO untuk akses database skor
    private final Map<Integer, SongInfo> songMap = new LinkedHashMap<>(); // Map penyimpan daftar lagu berdasarkan ID secara berurutan

    public GameController() { // Konstruktor untuk memuat daftar lagu ke dalam Map
        for (SongInfo s : SongInfo.getSongList()) { // Iterasi seluruh lagu bawaan dari SongInfo
            songMap.put(s.id, s); // Simpan pasangan (ID lagu, objek SongInfo) ke songMap
        }
    }

    /**
     * Mengambil data lagu berdasarkan ID menggunakan Map.
     * @param id ID lagu (1-10)
     * @return objek SongInfo atau null jika tidak ditemukan
     */
    public SongInfo getSongById(int id) { // Method pencarian lagu berdasarkan ID
        return songMap.get(id); // Ambil dan kembalikan objek SongInfo dari Map
    }

    /**
     * Memvalidasi nama pemain agar tidak kosong dan minimal 2 karakter.
     * @param name nama yang dimasukkan pengguna
     * @return nama yang sudah dirapikan (trim)
     * @throws InvalidPlayerNameException jika nama tidak valid
     */
    public String validatePlayerName(String name) throws InvalidPlayerNameException { // Method validasi input nama pemain
        if (name == null || name.trim().isEmpty()) { // Cek jika nama null atau hanya berisi spasi
            throw new InvalidPlayerNameException("Nama pemain tidak boleh kosong!"); // Lempar exception jika kosong
        }
        String trimmed = name.trim(); // Hapus spasi berlebih di awal dan akhir nama
        if (trimmed.length() < 2 || trimmed.length() > 20) { // Cek panjang nama harus antara 2 sampai 20 karakter
            throw new InvalidPlayerNameException("Nama pemain harus terdiri dari 2 sampai 20 karakter."); // Lempar exception jika panjang tidak sesuai
        }
        return trimmed; // Kembalikan nama yang sudah valid dan rapi
    }

    /**
     * Mengurutkan dan menyaring daftar skor berdasarkan difficulty memakai Comparator dan Lambda.
     * @param records daftar skor mentah
     * @param difficultyFilter filter kesulitan ("ALL", "EASY", "NORMAL", "HARD", "INSANE")
     * @return daftar skor yang sudah disaring dan diurutkan dari skor tertinggi
     */
    public List<ScoreRecord> filterAndSortScores(List<ScoreRecord> records, String difficultyFilter) { // Method filter dan sortir leaderboard
        return records.stream() // Ubah daftar skor menjadi aliran data (Stream)
                .filter(r -> difficultyFilter.equals("ALL") || r.getDifficulty().equalsIgnoreCase(difficultyFilter)) // Saring sesuai tingkat kesulitan (atau semua jika "ALL")
                .sorted(Comparator.comparingInt(ScoreRecord::getScore).reversed() // Urutkan dari skor tertinggi ke terendah
                        .thenComparingDouble(ScoreRecord::getAccuracy).reversed()) // Jika skor sama, urutkan berdasarkan akurasi tertinggi
                .collect(Collectors.toList()); // Kumpulkan kembali hasil Stream menjadi List
    }

    /**
     * Mengekspor daftar leaderboard ke berkas CSV (leaderboard_export.csv).
     * @param records daftar skor yang akan diekspor
     * @param filePath lokasi berkas CSV tujuan
     * @throws IOException jika gagal menulis berkas
     */
    public void exportLeaderboardToCSV(List<ScoreRecord> records, String filePath) throws IOException { // Method ekspor skor ke file CSV
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) { // Buka file tujuan dengan try-with-resources agar otomatis tertutup
            pw.println("ID,Player,Song,Difficulty,Score,MaxCombo,Accuracy,Grade"); // Tulis baris header kolom CSV
            for (ScoreRecord r : records) { // Iterasi setiap rekaman skor
                pw.printf("%d,\"%s\",\"%s\",%s,%d,%d,%.2f,%s%n", // Tulis data per baris dalam format CSV
                        r.getId(), r.getPlayerName(), r.getSongTitle(), // Masukkan ID, nama pemain, dan judul lagu
                        r.getDifficulty(), r.getScore(), r.getMaxCombo(), // Masukkan tingkat kesulitan, skor, dan kombo maksimal
                        r.getAccuracy(), r.getGrade()); // Masukkan akurasi (2 desimal) dan grade
            }
        }
    }

    /**
     * Menjalankan deteksi beat WAV di background thread memakai SwingWorker agar UI tidak freeze.
     */
    public SwingWorker<List<Long>, Void> detectBeatsAsync(SongInfo song, Consumer<List<Long>> onDone) { // Method deteksi beat secara asynchronous
        SwingWorker<List<Long>, Void> worker = new SwingWorker<>() { // Buat instance SwingWorker untuk tugas background
            @Override
            protected List<Long> doInBackground() { // Dijalankan di thread terpisah agar UI tetap responsif
                return BeatDetector.detectBeats(song.getWavPath(), song.difficulty); // Jalankan analisis beat pada file WAV
            }

            @Override
            protected void done() { // Dijalankan kembali di UI thread setelah proses selesai
                try {
                    if (!isCancelled()) onDone.accept(get()); // Kirim daftar waktu beat ke callback jika tidak dibatalkan
                } catch (Exception e) { // Tangkap error jika proses gagal
                    onDone.accept(new ArrayList<>()); // Kembalikan list kosong sebagai fallback
                }
            }
        };
        worker.execute(); // Mulai jalankan SwingWorker
        return worker; // Kembalikan objek worker agar bisa dibatalkan jika perlu
    }

    /**
     * Menyimpan skor ke MySQL di background thread memakai SwingWorker.
     */
    public void saveScoreAsync(ScoreRecord record, Consumer<String> onStatus) { // Method simpan skor secara asynchronous
        new SwingWorker<String, Void>() { // Buat SwingWorker anonim untuk operasi insert database
            @Override
            protected String doInBackground() { // Jalankan penyimpanan di background thread
                try {
                    scoreDAO.saveScore(record); // Simpan skor ke database melalui DAO
                    return "Skor tersimpan ke Database MySQL!"; // Kembalikan pesan sukses
                } catch (DatabaseOperationException e) { // Tangkap error jika database mati/gagal
                    return "Mode Offline: " + e.getMessage(); // Kembalikan pesan mode offline
                }
            }

            @Override
            protected void done() { // Dijalankan di UI thread setelah selesai
                try { onStatus.accept(get()); } catch (Exception ignored) {} // Kirim pesan status ke callback UI
            }
        }.execute(); // Langsung eksekusi SwingWorker
    }

    public List<ScoreRecord> loadTopScores(int limit) throws DatabaseOperationException { // Mengambil daftar skor tertinggi dari database
        return scoreDAO.getTopScores(limit); // Delegasikan ke ScoreDAO
    }

    public void deleteScore(int id) throws DatabaseOperationException { // Menghapus data skor berdasarkan ID
        scoreDAO.deleteScore(id); // Delegasikan ke ScoreDAO
    }
    
    public void updatePlayerName(int id, String newName) throws DatabaseOperationException { // Mengubah nama pemain pada rekaman skor tertentu
        scoreDAO.updatePlayerName(id, newName); // Delegasikan ke ScoreDAO
    }
}