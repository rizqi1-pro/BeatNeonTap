/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam pembuatan custom exception
 * InvalidPlayerNameException untuk menangani validasi input nama pemain yang tidak sesuai.
 */
package exception;

public class InvalidPlayerNameException extends GameException { // Subclass GameException khusus error validasi nama pemain
    public InvalidPlayerNameException(String message) { // Konstruktor dengan pesan kesalahan validasi
        super(message); // Meneruskan pesan error ke konstruktor GameException
    }
}