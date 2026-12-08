/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan interface Scoreable
 * sebagai kontrak OOP untuk pengali skor dan status bonus objek target.
 */
package model;

public interface Scoreable { // Mendeklarasikan interface Scoreable
    int getScoreMultiplier(); // Kontrak method untuk mengambil nilai pengali skor
    boolean isBonus(); // Kontrak method untuk mengecek apakah objek adalah bonus
}