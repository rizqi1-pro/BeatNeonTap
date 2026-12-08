/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan base custom exception
 * GameException sebagai kelas induk untuk seluruh penanganan error khusus di dalam game.
 */
package exception;

public class GameException extends Exception { // Kelas induk custom checked exception turunan dari Exception
    public GameException(String message) { // Konstruktor untuk error dengan pesan saja
        super(message); // Meneruskan pesan error ke konstruktor kelas induk Exception
    }
    public GameException(String message, Throwable cause) { // Konstruktor untuk error dengan pesan dan penyebab aslinya
        super(message, cause); // Meneruskan pesan dan objek penyebab error (cause) ke kelas induk
    }
}