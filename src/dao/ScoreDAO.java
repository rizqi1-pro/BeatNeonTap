package dao;

import exception.DatabaseOperationException;
import model.ScoreRecord;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ScoreDAO {

    /**
     * Menyimpan catatan skor baru ke tabel scores di MySQL.
     * @param record objek ScoreRecord yang akan disimpan
     * @throws DatabaseOperationException jika koneksi atau query gagal
     */
    public void saveScore(ScoreRecord record) throws DatabaseOperationException {
        String sql = "INSERT INTO scores (player_name, song_id, song_title, difficulty, score, max_combo, accuracy, grade) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, record.getPlayerName());
            ps.setInt(2, record.getSongId());
            ps.setString(3, record.getSongTitle());
            ps.setString(4, record.getDifficulty());
            ps.setInt(5, record.getScore());
            ps.setInt(6, record.getMaxCombo());
            ps.setDouble(7, record.getAccuracy());
            ps.setString(8, record.getGrade());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseOperationException("Gagal menyimpan skor. Pastikan XAMPP MySQL sudah aktif.", e);
        }
    }

    /**
     * Mengambil daftar skor tertinggi dari database.
     * @param limit jumlah maksimal baris yang diambil
     * @return daftar ScoreRecord terurut dari skor tertinggi
     * @throws DatabaseOperationException jika gagal membaca data
     */
    public List<ScoreRecord> getTopScores(int limit) throws DatabaseOperationException {
        List<ScoreRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM scores ORDER BY score DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ScoreRecord r = new ScoreRecord(
                        rs.getString("player_name"),
                        rs.getInt("song_id"),
                        rs.getString("song_title"),
                        rs.getString("difficulty"),
                        rs.getInt("score"),
                        rs.getInt("max_combo"),
                        rs.getDouble("accuracy"),
                        rs.getString("grade")
                    );
                    r.setId(rs.getInt("id"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseOperationException("Gagal memuat leaderboard. Periksa koneksi MySQL Anda.", e);
        }
        return list;
    }

    /**
     * Memperbarui nama pemain pada catatan skor tertentu (Update CRUD).
     * @param id ID catatan skor
     * @param newName nama pemain baru
     * @throws DatabaseOperationException jika update gagal
     */
    public void updatePlayerName(int id, String newName) throws DatabaseOperationException {
        String sql = "UPDATE scores SET player_name = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newName);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseOperationException("Gagal mengubah nama pemain di database.", e);
        }
    }

    /**
     * Menghapus catatan skor berdasarkan ID (Delete CRUD).
     * @param id ID catatan skor yang akan dihapus
     * @throws DatabaseOperationException jika penghapusan gagal
     */
    public void deleteScore(int id) throws DatabaseOperationException {
        String sql = "DELETE FROM scores WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseOperationException("Gagal menghapus data skor dari database.", e);
        }
    }
}