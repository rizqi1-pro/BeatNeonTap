/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam implementasi pola DAO (Data Access Object)
 * untuk operasi CRUD (Create, Read, Update, Delete) tabel scores menggunakan PreparedStatement.
 */
package dao;

import exception.DatabaseOperationException; // Import custom exception untuk error database
import model.ScoreRecord; // Import kelas model ScoreRecord
import java.sql.*; // Import seluruh kelas JDBC (Connection, PreparedStatement, ResultSet, SQLException)
import java.util.ArrayList; // Import ArrayList untuk menampung daftar skor
import java.util.List; // Import interface List

public class ScoreDAO { // Kelas DAO untuk menangani seluruh query database tabel scores

    /**
     * Menyimpan catatan skor baru ke tabel scores di MySQL.
     * @param record objek ScoreRecord yang akan disimpan
     * @throws DatabaseOperationException jika koneksi atau query gagal
     */
    public void saveScore(ScoreRecord record) throws DatabaseOperationException { // Operasi CREATE: simpan skor baru
        String sql = "INSERT INTO scores (player_name, song_id, song_title, difficulty, score, max_combo, accuracy, grade) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"; // Query SQL insert dengan 8 parameter
        try (Connection conn = DatabaseConnection.getConnection(); // Buka koneksi database (otomatis tertutup)
             PreparedStatement ps = conn.prepareStatement(sql)) { // Siapkan PreparedStatement untuk mencegah SQL Injection
            ps.setString(1, record.getPlayerName()); // Isi parameter 1: nama pemain
            ps.setInt(2, record.getSongId()); // Isi parameter 2: ID lagu
            ps.setString(3, record.getSongTitle()); // Isi parameter 3: judul lagu
            ps.setString(4, record.getDifficulty()); // Isi parameter 4: tingkat kesulitan
            ps.setInt(5, record.getScore()); // Isi parameter 5: total skor
            ps.setInt(6, record.getMaxCombo()); // Isi parameter 6: kombo tertinggi
            ps.setDouble(7, record.getAccuracy()); // Isi parameter 7: persentase akurasi
            ps.setString(8, record.getGrade()); // Isi parameter 8: grade akhir
            ps.executeUpdate(); // Eksekusi query INSERT ke database
        } catch (SQLException e) { // Tangkap error SQL jika koneksi/query gagal
            throw new DatabaseOperationException("Gagal menyimpan skor. Pastikan XAMPP MySQL sudah aktif.", e); // Bungkus ke custom exception
        }
    }

    /**
     * Mengambil daftar skor tertinggi dari database.
     * @param limit jumlah maksimal baris yang diambil
     * @return daftar ScoreRecord terurut dari skor tertinggi
     * @throws DatabaseOperationException jika gagal membaca data
     */
    public List<ScoreRecord> getTopScores(int limit) throws DatabaseOperationException { // Operasi READ: ambil daftar skor tertinggi
        List<ScoreRecord> list = new ArrayList<>(); // Inisialisasi list kosong penampung hasil query
        String sql = "SELECT * FROM scores ORDER BY score DESC LIMIT ?"; // Query ambil skor urut terbesar dengan batas jumlah
        try (Connection conn = DatabaseConnection.getConnection(); // Buka koneksi database
             PreparedStatement ps = conn.prepareStatement(sql)) { // Siapkan PreparedStatement
            ps.setInt(1, limit); // Isi parameter 1 dengan batas maksimal baris (limit)
            try (ResultSet rs = ps.executeQuery()) { // Eksekusi query SELECT dan tampung hasilnya di ResultSet
                while (rs.next()) { // Iterasi setiap baris data yang ditemukan
                    ScoreRecord r = new ScoreRecord( // Buat objek ScoreRecord dari kolom-kolom tabel
                        rs.getString("player_name"), // Ambil kolom player_name
                        rs.getInt("song_id"), // Ambil kolom song_id
                        rs.getString("song_title"), // Ambil kolom song_title
                        rs.getString("difficulty"), // Ambil kolom difficulty
                        rs.getInt("score"), // Ambil kolom score
                        rs.getInt("max_combo"), // Ambil kolom max_combo
                        rs.getDouble("accuracy"), // Ambil kolom accuracy
                        rs.getString("grade") // Ambil kolom grade
                    );
                    r.setId(rs.getInt("id")); // Set ID rekaman dari kolom primary key id
                    list.add(r); // Tambahkan objek ke dalam list
                }
            }
        } catch (SQLException e) { // Tangkap error SQL
            throw new DatabaseOperationException("Gagal memuat leaderboard. Periksa koneksi MySQL Anda.", e); // Lempar custom exception
        }
        return list; // Kembalikan daftar skor tertinggi
    }

    /**
     * Memperbarui nama pemain pada catatan skor tertentu (Update CRUD).
     * @param id ID catatan skor
     * @param newName nama pemain baru
     * @throws DatabaseOperationException jika update gagal
     */
    public void updatePlayerName(int id, String newName) throws DatabaseOperationException { // Operasi UPDATE: ubah nama pemain
        String sql = "UPDATE scores SET player_name = ? WHERE id = ?"; // Query SQL update berdasarkan ID
        try (Connection conn = DatabaseConnection.getConnection(); // Buka koneksi database
             PreparedStatement ps = conn.prepareStatement(sql)) { // Siapkan PreparedStatement
            ps.setString(1, newName); // Isi parameter 1 dengan nama baru
            ps.setInt(2, id); // Isi parameter 2 dengan ID target
            ps.executeUpdate(); // Eksekusi query UPDATE
        } catch (SQLException e) { // Tangkap error SQL
            throw new DatabaseOperationException("Gagal mengubah nama pemain di database.", e); // Lempar custom exception
        }
    }

    /**
     * Menghapus catatan skor berdasarkan ID (Delete CRUD).
     * @param id ID catatan skor yang akan dihapus
     * @throws DatabaseOperationException jika penghapusan gagal
     */
    public void deleteScore(int id) throws DatabaseOperationException { // Operasi DELETE: hapus skor berdasarkan ID
        String sql = "DELETE FROM scores WHERE id = ?"; // Query SQL delete berdasarkan ID
        try (Connection conn = DatabaseConnection.getConnection(); // Buka koneksi database
             PreparedStatement ps = conn.prepareStatement(sql)) { // Siapkan PreparedStatement
            ps.setInt(1, id); // Isi parameter 1 dengan ID yang akan dihapus
            ps.executeUpdate(); // Eksekusi query DELETE
        } catch (SQLException e) { // Tangkap error SQL
            throw new DatabaseOperationException("Gagal menghapus data skor dari database.", e); // Lempar custom exception
        }
    }
}