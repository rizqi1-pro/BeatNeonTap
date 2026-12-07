package audio;

import javax.sound.sampled.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * BeatDetector menganalisis berkas audio WAV secara langsung menggunakan
 * Low-Pass Filter (fokus frekuensi bass/kick) dan Onset Energy Flux
 * agar waktu kemunculan lingkaran benar-benar sinkron dengan ketukan asli lagu.
 */
public class BeatDetector {

    /**
     * Mendeteksi daftar waktu ketukan (dalam milidetik) dari berkas WAV.
     * @param wavPath lokasi file .wav
     * @param difficulty tingkat kesulitan ("EASY", "NORMAL", "HARD", "INSANE")
     * @return daftar timestamp beat dalam milidetik
     */
    public static List<Long> detectBeats(String wavPath, String difficulty) {
        List<Long> beats = new ArrayList<>();
        File file = new File(wavPath);
        if (!file.exists()) {
            return beats;
        }

        try (AudioInputStream originalStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = originalStream.getFormat();
            // Pastikan format dibaca sebagai PCM 16-bit Signed Little-Endian
            AudioFormat decodedFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false
            );

            try (AudioInputStream din = AudioSystem.getAudioInputStream(decodedFormat, originalStream)) {
                float sampleRate = decodedFormat.getSampleRate();
                int channels = decodedFormat.getChannels();
                int frameSize = decodedFormat.getFrameSize();

                // Window analisis ~20ms (lebih presisi daripada 40-50ms)
                int samplesPerWindow = (int) (sampleRate * 0.020);
                byte[] buffer = new byte[samplesPerWindow * frameSize];

                // Low-pass filter sederhana (~180 Hz) untuk mengisolasi hentakan kick/bass
                double rc = 1.0 / (2.0 * Math.PI * 180.0);
                double dt = 1.0 / sampleRate;
                double alpha = dt / (rc + dt);
                double lpSample = 0.0;

                List<Double> bassEnergies = new ArrayList<>();
                int bytesRead;

                while ((bytesRead = din.read(buffer)) != -1) {
                    int framesRead = bytesRead / frameSize;
                    if (framesRead == 0) continue;

                    double energySum = 0.0;
                    for (int i = 0; i < framesRead; i++) {
                        int offset = i * frameSize;
                        // Gabungkan channel (mono mix)
                        double mono = 0.0;
                        for (int ch = 0; ch < channels; ch++) {
                            int lo = buffer[offset + ch * 2] & 0xFF;
                            int hi = buffer[offset + ch * 2 + 1];
                            short sample = (short) ((hi << 8) | lo);
                            mono += sample / 32768.0;
                        }
                        mono /= channels;

                        // Terapkan Low-Pass Filter agar vokal tidak mengganggu deteksi beat
                        lpSample = lpSample + alpha * (mono - lpSample);
                        energySum += lpSample * lpSample;
                    }
                    bassEnergies.add(Math.sqrt(energySum / framesRead));
                }

                // Hitung Onset Flux (lonjakan energi positif dari frame sebelumnya)
                int n = bassEnergies.size();
                if (n < 10) return beats;

                double[] flux = new double[n];
                for (int i = 1; i < n; i++) {
                    double diff = bassEnergies.get(i) - bassEnergies.get(i - 1);
                    flux[i] = Math.max(0.0, diff);
                }

                // Pengaturan sensitivitas & jarak minimal antar lingkaran sesuai difficulty
                long minGapMs;
                double sensitivity;
                switch (difficulty.toUpperCase()) {
                    case "EASY":
                        minGapMs = 620;
                        sensitivity = 1.65;
                        break;
                    case "NORMAL":
                        minGapMs = 430;
                        sensitivity = 1.45;
                        break;
                    case "HARD":
                        minGapMs = 290;
                        sensitivity = 1.30;
                        break;
                    case "INSANE":
                        minGapMs = 190;
                        sensitivity = 1.18;
                        break;
                    default:
                        minGapMs = 430;
                        sensitivity = 1.45;
                }

                // Adaptive Threshold + Local Peak Picking
                int historyRadius = 25; // ±0.5 detik di sekitar frame
                long lastBeatMs = -minGapMs;
                double minNoiseFloor = 0.008; // Abaikan bagian lagu yang hening

                for (int i = 2; i < n - 2; i++) {
                    // Pastikan titik ini adalah puncak lokal (lebih tinggi dari tetangganya)
                    if (flux[i] < minNoiseFloor || flux[i] <= flux[i - 1] || flux[i] < flux[i + 1]) {
                        continue;
                    }

                    // Hitung rata-rata flux lokal
                    int start = Math.max(0, i - historyRadius);
                    int end = Math.min(n - 1, i + historyRadius);
                    double localAvg = 0.0;
                    for (int j = start; j <= end; j++) {
                        localAvg += flux[j];
                    }
                    localAvg /= (end - start + 1);

                    // Jika lonjakan bass melewati threshold adaptif -> catat sebagai beat!
                    if (flux[i] > localAvg * sensitivity) {
                        long timeMs = Math.round(i * 20.0); // 20ms per window
                        // Mulai munculkan lingkaran setelah 1.2 detik agar pemain sempat siap
                        if (timeMs >= 1200 && (timeMs - lastBeatMs) >= minGapMs) {
                            beats.add(timeMs);
                            lastBeatMs = timeMs;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("BeatDetector gagal membaca WAV: " + e.getMessage());
        }

        return beats;
    }
}