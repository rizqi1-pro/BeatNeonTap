/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam konfigurasi koneksi JDBC
 * ke database MySQL menggunakan DriverManager dan pengecekan driver Connector/J.
 */
package dao;

import java.sql.Connection; // Import interface Connection untuk objek koneksi database
import java.sql.DriverManager; // Import DriverManager untuk membuka koneksi JDBC
import java.sql.SQLException; // Import SQLException untuk menangani error SQL

public class DatabaseConnection { // Kelas utilitas untuk mengelola koneksi ke database MySQL
    private static final String URL = "jdbc:mysql://localhost:3306/osu_game_db"; // Alamat URL database MySQL lokal
    private static final String USER = "root"; // Username default XAMPP MySQL
    private static final String PASS = ""; // Password default XAMPP MySQL (kosong)

    // Method statis untuk mendapatkan objek koneksi aktif ke database
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver"); // Memuat kelas driver MySQL Connector/J
        } catch (ClassNotFoundException e) { // Tangkap error jika library driver belum terpasang
            throw new SQLException("Driver MySQL Connector/J belum ditambahkan ke Libraries project!", e); // Lempar pesan error yang jelas
        }
        return DriverManager.getConnection(URL, USER, PASS); // Buka dan kembalikan koneksi ke database
    }
}