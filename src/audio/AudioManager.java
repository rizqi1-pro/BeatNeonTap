package audio;

import exception.AudioLoadException;
import model.SongInfo;
import javax.sound.midi.*;
import javax.sound.sampled.*;
import java.io.File;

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
public class AudioManager {
    private static AudioManager instance;
    private Clip bgmClip;
    private Synthesizer synth;
    private MidiChannel melodyChannel;
    private MidiChannel drumChannel;
    private boolean usingWav = false;

    private AudioManager() {
        try {
            synth = MidiSystem.getSynthesizer();
            synth.open();
            MidiChannel[] channels = synth.getChannels();
            melodyChannel = channels[0];
            melodyChannel.programChange(80);
            drumChannel = channels[9];
        } catch (Exception e) {
            System.err.println("MIDI Synthesizer tidak tersedia: " + e.getMessage());
        }
    }

    public static AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    public boolean startSong(SongInfo song) throws AudioLoadException {
        stopSong();
        File wavFile = new File(song.getWavPath());
        if (wavFile.exists()) {
            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(wavFile);
                bgmClip = AudioSystem.getClip();
                bgmClip.open(ais);
                bgmClip.start();
                usingWav = true;
                return true;
            } catch (Exception e) {
                usingWav = false;
                throw new AudioLoadException("Berkas audio WAV rusak atau tidak didukung, beralih ke mode MIDI.", e);
            }
        }
        usingWav = false;
        return false;
    }

    public boolean isUsingWav() {
        return usingWav;
    }

    // Ambil durasi asli lagu WAV dalam milidetik (untuk main sampai full)
    public long getSongDurationMs(SongInfo song) {
        if (usingWav && bgmClip != null) {
            return bgmClip.getMicrosecondLength() / 1000L;
        }
        return song.durationSec * 1000L;
    }

    // Ambil posisi waktu audio asli (anti-drift / tidak meleset dari beat)
    public long getSongPositionMs(long fallbackStartTimeMs) {
        if (usingWav && bgmClip != null) {
            return bgmClip.getMicrosecondPosition() / 1000L;
        }
        return System.currentTimeMillis() - fallbackStartTimeMs;
    }

    public boolean isSongFinished(long elapsedMs, long totalDurationMs) {
        if (usingWav && bgmClip != null) {
            return !bgmClip.isRunning() && elapsedMs >= totalDurationMs - 200;
        }
        return elapsedMs > totalDurationMs + 1000;
    }

    public void playMidiBeat(SongInfo song, int beatIndex) {
        if (usingWav || melodyChannel == null) return;
        int note = song.melodyNotes[beatIndex % song.melodyNotes.length];
        melodyChannel.allNotesOff();
        melodyChannel.noteOn(note, 75);
        if (drumChannel != null) {
            drumChannel.noteOn(beatIndex % 2 == 0 ? 36 : 38, 80);
        }
    }

    public void playHitSound(boolean isBonus) {
        if (drumChannel != null) {
            drumChannel.noteOn(isBonus ? 49 : 37, 100);
        }
    }

    public void playMissSound() {
        if (melodyChannel != null) {
            melodyChannel.noteOn(38, 60);
        }
    }

    public void stopSong() {
        if (bgmClip != null) {
            bgmClip.stop();
            bgmClip.close();
            bgmClip = null;
        }
        if (melodyChannel != null) {
            melodyChannel.allNotesOff();
        }
    }
}