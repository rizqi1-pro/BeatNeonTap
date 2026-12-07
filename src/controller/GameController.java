package controller;

import audio.BeatDetector;
import dao.ScoreDAO;
import exception.DatabaseOperationException;
import exception.InvalidPlayerNameException;
import model.ScoreRecord;
import model.SongInfo;

import javax.swing.SwingWorker;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class GameController {
    private final ScoreDAO scoreDAO = new ScoreDAO();
    private final Map<Integer, SongInfo> songMap = new LinkedHashMap<>();

    public GameController() {
        for (SongInfo s : SongInfo.getSongList()) {
            songMap.put(s.id, s);
        }
    }

    /**
     * Mengambil data lagu berdasarkan ID menggunakan Map.
     * @param id ID lagu (1-10)
     * @return objek SongInfo atau null jika tidak ditemukan
     */
    public SongInfo getSongById(int id) {
        return songMap.get(id);
    }

    /**
     * Memvalidasi nama pemain agar tidak kosong dan minimal 2 karakter.
     * @param name nama yang dimasukkan pengguna
     * @return nama yang sudah dirapikan (trim)
     * @throws InvalidPlayerNameException jika nama tidak valid
     */
    public String validatePlayerName(String name) throws InvalidPlayerNameException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidPlayerNameException("Nama pemain tidak boleh kosong!");
        }
        String trimmed = name.trim();
        if (trimmed.length() < 2 || trimmed.length() > 20) {
            throw new InvalidPlayerNameException("Nama pemain harus terdiri dari 2 sampai 20 karakter.");
        }
        return trimmed;
    }

    /**
     * Mengurutkan dan menyaring daftar skor berdasarkan difficulty memakai Comparator dan Lambda.
     * @param records daftar skor mentah
     * @param difficultyFilter filter kesulitan ("ALL", "EASY", "NORMAL", "HARD", "INSANE")
     * @return daftar skor yang sudah disaring dan diurutkan dari skor tertinggi
     */
    public List<ScoreRecord> filterAndSortScores(List<ScoreRecord> records, String difficultyFilter) {
        return records.stream()
                .filter(r -> difficultyFilter.equals("ALL") || r.getDifficulty().equalsIgnoreCase(difficultyFilter))
                .sorted(Comparator.comparingInt(ScoreRecord::getScore).reversed()
                        .thenComparingDouble(ScoreRecord::getAccuracy).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Mengekspor daftar leaderboard ke berkas CSV (leaderboard_export.csv).
     * @param records daftar skor yang akan diekspor
     * @param filePath lokasi berkas CSV tujuan
     * @throws IOException jika gagal menulis berkas
     */
    public void exportLeaderboardToCSV(List<ScoreRecord> records, String filePath) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            pw.println("ID,Player,Song,Difficulty,Score,MaxCombo,Accuracy,Grade");
            for (ScoreRecord r : records) {
                pw.printf("%d,\"%s\",\"%s\",%s,%d,%d,%.2f,%s%n",
                        r.getId(), r.getPlayerName(), r.getSongTitle(),
                        r.getDifficulty(), r.getScore(), r.getMaxCombo(),
                        r.getAccuracy(), r.getGrade());
            }
        }
    }

    /**
     * Menjalankan deteksi beat WAV di background thread memakai SwingWorker agar UI tidak freeze.
     */
    public SwingWorker<List<Long>, Void> detectBeatsAsync(SongInfo song, Consumer<List<Long>> onDone) {
        SwingWorker<List<Long>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Long> doInBackground() {
                return BeatDetector.detectBeats(song.getWavPath(), song.difficulty);
            }

            @Override
            protected void done() {
                try {
                    if (!isCancelled()) onDone.accept(get());
                } catch (Exception e) {
                    onDone.accept(new ArrayList<>());
                }
            }
        };
        worker.execute();
        return worker;
    }

    /**
     * Menyimpan skor ke MySQL di background thread memakai SwingWorker.
     */
    public void saveScoreAsync(ScoreRecord record, Consumer<String> onStatus) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    scoreDAO.saveScore(record);
                    return "Skor tersimpan ke Database MySQL!";
                } catch (DatabaseOperationException e) {
                    return "Mode Offline: " + e.getMessage();
                }
            }

            @Override
            protected void done() {
                try { onStatus.accept(get()); } catch (Exception ignored) {}
            }
        }.execute();
    }

    public List<ScoreRecord> loadTopScores(int limit) throws DatabaseOperationException {
        return scoreDAO.getTopScores(limit);
    }

    public void deleteScore(int id) throws DatabaseOperationException {
        scoreDAO.deleteScore(id);
    }
    
    public void updatePlayerName(int id, String newName) throws DatabaseOperationException {
        scoreDAO.updatePlayerName(id, newName);
    }
}