/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam pembuatan entry point aplikasi
 * dan inisialisasi jendela utama (JFrame) Java Swing secara thread-safe menggunakan SwingUtilities.
 */
package main;

import view.GamePanel; // Import panel utama permainan dari package view
import javax.swing.JFrame; // Import JFrame untuk membuat jendela aplikasi desktop
import javax.swing.SwingUtilities; // Import SwingUtilities untuk menjalankan GUI di Event Dispatch Thread (EDT)

public class Main { // Kelas utama sebagai titik awal eksekusi program
    public static void main(String[] args) { // Method main yang pertama kali dijalankan JVM
        SwingUtilities.invokeLater(() -> { // Menjadwalkan pembuatan UI di Event Dispatch Thread agar thread-safe
            JFrame frame = new JFrame("BEAT NEON TAP"); // Membuat jendela utama dengan judul "BEAT NEON TAP"
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Menghentikan program sepenuhnya saat jendela ditutup
            frame.setResizable(false); // Mengunci ukuran jendela agar tidak bisa diubah-ubah
            frame.add(new GamePanel()); // Menambahkan panel utama GamePanel ke dalam jendela
            frame.pack(); // Menyesuaikan ukuran jendela secara otomatis mengikuti ukuran preferred GamePanel
            frame.setLocationRelativeTo(null); // Memposisikan jendela tepat di tengah layar monitor
            frame.setVisible(true); // Menampilkan jendela aplikasi ke layar
        });
    }
}