package audio;

import javax.sound.sampled.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class BeatDetector {

    /**
     * Membaca file .wav dan mendeteksi waktu (ms) setiap hentakan beat aslinya.
     */
    public static List<Long> detectBeats(String wavPath, String difficulty) {
        List<Long> beats = new ArrayList<>();
        File file = new File(wavPath);
        if (!file.exists()) return beats;

        // Jarak minimal antar lingkaran berdasarkan tingkat kesulitan
        long minGapMs = switch (difficulty) {
            case "EASY" -> 480;
            case "NORMAL" -> 340;
            case "HARD" -> 250;
            default -> 190; // INSANE
        };

        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = rawStream.getFormat();
            AudioFormat decodedFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                baseFormat.getSampleRate(),
                16,
                baseFormat.getChannels(),
                baseFormat.getChannels() * 2,
                baseFormat.getSampleRate(),
                false
            );

            try (AudioInputStream din = AudioSystem.getAudioInputStream(decodedFormat, rawStream)) {
                int channels = decodedFormat.getChannels();
                float sampleRate = decodedFormat.getSampleRate();
                int framesPerChunk = 1024; // ~23ms per potongan audio
                byte[] buffer = new byte[framesPerChunk * channels * 2];

                List<Double> energies = new ArrayList<>();
                int bytesRead;
                while ((bytesRead = din.read(buffer)) != -1) {
                    double sumSq = 0;
                    int sampleCount = bytesRead / 2;
                    for (int i = 0; i < bytesRead - 1; i += 2) {
                        short sample = (short) ((buffer[i + 1] << 8) | (buffer[i] & 0xFF));
                        sumSq += sample * (double) sample;
                    }
                    energies.add(Math.sqrt(sumSq / Math.max(1, sampleCount)));
                }

                // Deteksi puncak energi (beat) dibanding rata-rata 1 detik sekitarnya
                int window = 43;
                long lastBeatMs = -minGapMs;
                double chunkDurationMs = (framesPerChunk * 1000.0) / sampleRate;

                for (int i = 0; i < energies.size(); i++) {
                    int start = Math.max(0, i - window / 2);
                    int end = Math.min(energies.size() - 1, i + window / 2);
                    double avg = 0;
                    for (int j = start; j <= end; j++) avg += energies.get(j);
                    avg /= (end - start + 1);

                    double current = energies.get(i);
                    long timeMs = Math.round(i * chunkDurationMs);

                    // Jika volume/hentakan melonjak > 1.32x rata-rata & tidak terlalu hening
                    if (timeMs > 1200 && current > avg * 1.32 && current > 1200 && (timeMs - lastBeatMs) >= minGapMs) {
                        beats.add(timeMs);
                        lastBeatMs = timeMs;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Gagal deteksi beat WAV: " + e.getMessage());
        }
        return beats;
    }
}