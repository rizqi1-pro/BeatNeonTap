/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam pembuatan custom exception
 * AudioLoadException untuk menangani kegagalan pemuatan atau pemutaran file audio.
 */
package exception;

public class AudioLoadException extends GameException { // Subclass GameException khusus error audio
    public AudioLoadException(String message, Throwable cause) { // Konstruktor dengan pesan error dan penyebab aslinya
        super(message, cause); // Meneruskan pesan dan penyebab error ke konstruktor GameException
    }
}