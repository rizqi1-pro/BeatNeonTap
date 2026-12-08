/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam pembuatan custom exception
 * DatabaseOperationException untuk menangani kegagalan koneksi atau query MySQL.
 */
package exception;

public class DatabaseOperationException extends GameException { // Subclass GameException khusus error operasi database
    public DatabaseOperationException(String message, Throwable cause) { // Konstruktor dengan pesan error dan penyebab aslinya (SQLException)
        super(message, cause); // Meneruskan pesan dan penyebab error ke konstruktor GameException
    }
}