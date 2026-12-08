/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan kelas AudioManager
 * dengan pola Singleton untuk mengelola pemutaran audio WAV (Clip) dan fallback MIDI Synthesizer,
 * sinkronisasi posisi waktu audio (anti-drift), serta efek suara hit/miss.
 */
package audio;

import exception.AudioLoadException; // Import custom exception untuk kegagalan muat audio
import model.SongInfo; // Import kelas model metadata lagu
import javax.sound.midi.*; // Import library MIDI untuk synthesizer dan efek suara
import javax.sound.sampled.*; // Import library audio sampled untuk pemutaran file WAV
import java.io.File; // Import kelas File untuk membaca berkas audio lokal

/**
 * Kelas AudioManager menerapkan Singleton Pattern untuk memastikan hanya ada satu
 * pengelola perangkat audio (Clip WAV dan MIDI Synthesizer) yang aktif selama aplikasi berjalan.
 * Pola ini mencegah konflik akses sound card serta kebocoran memori akibat banyak objek
 * synthesizer yang terbuka bersamaan.
 *
 * Dua kemungkinan nyata yang membuatnya perlu:
 * 1. Saat pemain berpindah cepat dari menu ke gameplay atau mengganti lagu, tanpa Singleton
 *    dua lagu dapat terputar bersamaan dan saling bertumpuk.
 * 2. Pada sistem operasi tertentu, membuka lebih dari satu instance MidiSystem.getSynthesizer()
 *    secara paralel dapat menyebabkan kegagalan perangkat audio (MidiUnavailableException).
 */
public class AudioManager { // Kelas pengelola audio utama dengan pola Singleton
    private static AudioManager instance; // Satu-satunya instance statis AudioManager
    private Clip bgmClip; // Objek Clip untuk memutar musik latar berformat WAV
    private Synthesizer synth; // Objek MIDI Synthesizer untuk melodi fallback dan efek suara
    private MidiChannel melodyChannel; // Channel MIDI 0 untuk nada melodi
    private MidiChannel drumChannel; // Channel MIDI 9 (standar GM) untuk suara perkusi/drum
    private boolean usingWav = false; // Penanda apakah lagu saat ini memakai file WAV atau mode MIDI

    private AudioManager() { // Konstruktor private agar tidak bisa diinstansiasi langsung dari luar (Singleton)
        try {
            synth = MidiSystem.getSynthesizer(); // Ambil perangkat MIDI Synthesizer bawaan sistem
            synth.open(); // Buka akses ke synthesizer
            MidiChannel[] channels = synth.getChannels(); // Ambil daftar channel MIDI yang tersedia
            melodyChannel = channels[0]; // Gunakan channel 0 untuk melodi
            melodyChannel.programChange(80); // Ubah instrumen channel 0 ke Lead Synth (kode 80)
            drumChannel = channels[9]; // Gunakan channel 9 untuk suara drum/efek hit
        } catch (Exception e) { // Tangkap error jika perangkat MIDI tidak tersedia
            System.err.println("MIDI Synthesizer tidak tersedia: " + e.getMessage()); // Tampilkan pesan error di konsol
        }
    }

    public static AudioManager getInstance() { // Method statis untuk mengakses satu-satunya instance AudioManager
        if (instance == null) { // Jika instance belum pernah dibuat
            instance = new AudioManager(); // Buat instance baru
        }
        return instance; // Kembalikan instance yang sudah ada
    }

    public boolean startSong(SongInfo song) throws AudioLoadException { // Memulai pemutaran lagu (WAV atau fallback MIDI)
        stopSong(); // Hentikan lagu sebelumnya agar tidak bertumpuk
        File wavFile = new File(song.getWavPath()); // Arahkan ke file WAV sesuai path lagu
        if (wavFile.exists()) { // Cek apakah file WAV tersedia di folder audio
            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(wavFile); // Baca aliran data audio dari file WAV
                bgmClip = AudioSystem.getClip(); // Buat objek Clip baru
                bgmClip.open(ais); // Muat data audio ke dalam Clip
                bgmClip.start(); // Mulai putar musik WAV
                usingWav = true; // Tandai sedang menggunakan mode WAV
                return true; // Kembalikan true (berhasil putar WAV)
            } catch (Exception e) { // Tangkap error jika file WAV rusak/tidak didukung
                usingWav = false; // Matikan penanda mode WAV
                throw new AudioLoadException("Berkas audio WAV rusak atau tidak didukung, beralih ke mode MIDI.", e); // Lempar custom exception
            }
        }
        usingWav = false; // Jika file WAV tidak ada, gunakan mode MIDI
        return false; // Kembalikan false (berjalan di mode MIDI)
    }

    public boolean isUsingWav() { // Mengecek apakah saat ini sedang memutar file WAV
        return usingWav; // Kembalikan status usingWav
    }

    // Ambil durasi asli lagu WAV dalam milidetik (untuk main sampai full)
    public long getSongDurationMs(SongInfo song) { // Mengambil total durasi lagu dalam milidetik
        if (usingWav && bgmClip != null) { // Jika memakai WAV dan Clip aktif
            return bgmClip.getMicrosecondLength() / 1000L; // Konversi durasi mikrodetik ke milidetik
        }
        return song.durationSec * 1000L; // Fallback: gunakan durasi dari metadata SongInfo
    }

    // Ambil posisi waktu audio asli (anti-drift / tidak meleset dari beat)
    public long getSongPositionMs(long fallbackStartTimeMs) { // Mengambil posisi waktu putar lagu saat ini
        if (usingWav && bgmClip != null) { // Jika memakai WAV dan Clip aktif
            return bgmClip.getMicrosecondPosition() / 1000L; // Ambil posisi asli hardware audio (milidetik)
        }
        return System.currentTimeMillis() - fallbackStartTimeMs; // Fallback: hitung selisih waktu sistem
    }

    public boolean isSongFinished(long elapsedMs, long totalDurationMs) { // Mengecek apakah lagu sudah selesai diputar
        if (usingWav && bgmClip != null) { // Jika memakai WAV
            return !bgmClip.isRunning() && elapsedMs >= totalDurationMs - 200; // Selesai jika Clip berhenti di akhir durasi
        }
        return elapsedMs > totalDurationMs + 1000; // Fallback MIDI: selesai jika melewati durasi + 1 detik
    }

    public void playMidiBeat(SongInfo song, int beatIndex) { // Memainkan satu ketukan nada MIDI (saat mode non-WAV)
        if (usingWav || melodyChannel == null) return; // Abaikan jika sedang memakai WAV atau MIDI tidak siap
        int note = song.melodyNotes[beatIndex % song.melodyNotes.length]; // Pilih nada melodi secara berulang sesuai indeks beat
        melodyChannel.allNotesOff(); // Matikan nada sebelumnya agar tidak tumpang tindih
        melodyChannel.noteOn(note, 75); // Bunyikan nada melodi dengan volume (velocity) 75
        if (drumChannel != null) { // Jika channel drum tersedia
            drumChannel.noteOn(beatIndex % 2 == 0 ? 36 : 38, 80); // Bunyikan kick (36) di beat genap dan snare (38) di beat ganjil
        }
    }

    public void playHitSound(boolean isBonus) { // Memainkan efek suara saat lingkaran berhasil diklik
        if (drumChannel != null) { // Jika channel drum tersedia
            drumChannel.noteOn(isBonus ? 49 : 37, 100); // Suara simbal (49) untuk bonus, rimshot (37) untuk normal
        }
    }

    public void playMissSound() { // Memainkan efek suara saat klik meleset (miss)
        if (melodyChannel != null) { // Jika channel melodi tersedia
            melodyChannel.noteOn(38, 60); // Bunyikan nada rendah pelan sebagai tanda miss
        }
    }

    public void stopSong() { // Menghentikan seluruh audio yang sedang berjalan
        if (bgmClip != null) { // Jika Clip WAV sedang terbuka
            bgmClip.stop(); // Hentikan pemutaran
            bgmClip.close(); // Tutup dan bebaskan resource Clip
            bgmClip = null; // Kosongkan referensi Clip
        }
        if (melodyChannel != null) { // Jika channel melodi aktif
            melodyChannel.allNotesOff(); // Hentikan semua nada MIDI yang masih berbunyi
        }
    }
}