package dao;

import model.ScoreRecord;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ScoreDAO {

    public boolean saveScore(ScoreRecord record) {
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
            return true;
        } catch (SQLException e) {
            System.err.println("[DB Offline] Skor tidak tersimpan ke MySQL: " + e.getMessage());
            return false;
        }
    }

    public List<ScoreRecord> getTopScores(int limit) {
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
            System.err.println("[DB Offline] Gagal memuat leaderboard: " + e.getMessage());
        }
        return list;
    }
}