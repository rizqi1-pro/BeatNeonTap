/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam implementasi algoritma deteksi beat WAV
 * menggunakan Low-Pass Filter (frekuensi bass/kick), perhitungan Onset Energy Flux,
 * serta Adaptive Threshold dan Local Peak Picking sesuai tingkat kesulitan.
 */
package audio;

import javax.sound.sampled.*; // Import library audio untuk membaca stream dan format PCM WAV
import java.io.File; // Import kelas File untuk mengecek keberadaan file WAV
import java.util.ArrayList; // Import ArrayList untuk menampung daftar timestamp beat
import java.util.List; // Import interface List

/**
 * BeatDetector menganalisis berkas audio WAV secara langsung menggunakan
 * Low-Pass Filter (fokus frekuensi bass/kick) dan Onset Energy Flux
 * agar waktu kemunculan lingkaran benar-benar sinkron dengan ketukan asli lagu.
 */
public class BeatDetector { // Kelas utilitas untuk mendeteksi ketukan (beat) dari file WAV

    /**
     * Mendeteksi daftar waktu ketukan (dalam milidetik) dari berkas WAV.
     * @param wavPath lokasi file .wav
     * @param difficulty tingkat kesulitan ("EASY", "NORMAL", "HARD", "INSANE")
     * @return daftar timestamp beat dalam milidetik
     */
    public static List<Long> detectBeats(String wavPath, String difficulty) { // Method statis utama deteksi beat
        List<Long> beats = new ArrayList<>(); // List penampung hasil waktu beat (milidetik)
        File file = new File(wavPath); // Buat objek File dari path WAV
        if (!file.exists()) { // Jika file tidak ditemukan
            return beats; // Kembalikan list kosong
        }

        try (AudioInputStream originalStream = AudioSystem.getAudioInputStream(file)) { // Buka stream audio asli (otomatis tertutup)
            AudioFormat baseFormat = originalStream.getFormat(); // Ambil format audio asli dari file
            // Pastikan format dibaca sebagai PCM 16-bit Signed Little-Endian
            AudioFormat decodedFormat = new AudioFormat( // Buat format target standar agar mudah dihitung
                    AudioFormat.Encoding.PCM_SIGNED, // Encoding PCM bertanda (signed)
                    baseFormat.getSampleRate(), // Pertahankan sample rate asli (misal 44100 Hz)
                    16, // Resolusi 16-bit per sampel
                    baseFormat.getChannels(), // Pertahankan jumlah channel (mono/stereo)
                    baseFormat.getChannels() * 2, // Ukuran 1 frame = jumlah channel x 2 byte (16-bit)
                    baseFormat.getSampleRate(), // Frame rate sama dengan sample rate
                    false // Little-endian (urutan byte standar WAV)
            );

            try (AudioInputStream din = AudioSystem.getAudioInputStream(decodedFormat, originalStream)) { // Konversi stream ke format PCM 16-bit
                float sampleRate = decodedFormat.getSampleRate(); // Simpan sample rate audio
                int channels = decodedFormat.getChannels(); // Simpan jumlah channel audio
                int frameSize = decodedFormat.getFrameSize(); // Simpan ukuran byte per frame

                // Window analisis ~20ms (lebih presisi daripada 40-50ms)
                int samplesPerWindow = (int) (sampleRate * 0.020); // Hitung jumlah sampel dalam 1 jendela 20ms
                byte[] buffer = new byte[samplesPerWindow * frameSize]; // Siapkan buffer pembacaan per jendela

                // Low-pass filter sederhana (~180 Hz) untuk mengisolasi hentakan kick/bass
                double rc = 1.0 / (2.0 * Math.PI * 180.0); // Konstanta waktu RC untuk cutoff frekuensi 180 Hz
                double dt = 1.0 / sampleRate; // Interval waktu antar sampel (delta t)
                double alpha = dt / (rc + dt); // Koefisien smoothing Low-Pass Filter
                double lpSample = 0.0; // Menyimpan nilai sampel terfilter sebelumnya

                List<Double> bassEnergies = new ArrayList<>(); // List penyimpan energi RMS bass tiap jendela 20ms
                int bytesRead; // Jumlah byte yang terbaca di setiap iterasi

                while ((bytesRead = din.read(buffer)) != -1) { // Baca audio per jendela sampai habis
                    int framesRead = bytesRead / frameSize; // Hitung jumlah frame yang berhasil dibaca
                    if (framesRead == 0) continue; // Lewati jika tidak ada frame

                    double energySum = 0.0; // Akumulator kuadrat amplitudo untuk hitung RMS
                    for (int i = 0; i < framesRead; i++) { // Iterasi setiap frame dalam jendela
                        int offset = i * frameSize; // Posisi byte awal frame ke-i
                        // Gabungkan channel (mono mix)
                        double mono = 0.0; // Nilai sampel gabungan mono
                        for (int ch = 0; ch < channels; ch++) { // Iterasi tiap channel (kiri/kanan)
                            int lo = buffer[offset + ch * 2] & 0xFF; // Ambil byte rendah (unsigned)
                            int hi = buffer[offset + ch * 2 + 1]; // Ambil byte tinggi (signed)
                            short sample = (short) ((hi << 8) | lo); // Gabungkan 2 byte menjadi nilai 16-bit
                            mono += sample / 32768.0; // Normalisasi amplitudo ke rentang -1.0 sampai 1.0
                        }
                        mono /= channels; // Rata-ratakan seluruh channel menjadi mono

                        // Terapkan Low-Pass Filter agar vokal tidak mengganggu deteksi beat
                        lpSample = lpSample + alpha * (mono - lpSample); // Saring frekuensi tinggi, sisakan bass
                        energySum += lpSample * lpSample; // Tambahkan kuadrat sampel ke total energi
                    }
                    bassEnergies.add(Math.sqrt(energySum / framesRead)); // Simpan nilai RMS (Root Mean Square) energi jendela ini
                }

                // Hitung Onset Flux (lonjakan energi positif dari frame sebelumnya)
                int n = bassEnergies.size(); // Total jumlah jendela analisis
                if (n < 10) return beats; // Batalkan jika audio terlalu pendek

                double[] flux = new double[n]; // Array penyimpan nilai lonjakan energi (onset flux)
                for (int i = 1; i < n; i++) { // Iterasi mulai dari jendela kedua
                    double diff = bassEnergies.get(i) - bassEnergies.get(i - 1); // Hitung selisih energi dengan jendela sebelumnya
                    flux[i] = Math.max(0.0, diff); // Hanya ambil lonjakan positif (energi naik)
                }

                // Pengaturan sensitivitas & jarak minimal antar lingkaran sesuai difficulty
                long minGapMs; // Jarak waktu minimal antar beat (milidetik)
                double sensitivity; // Pengali threshold sensitivitas deteksi
                switch (difficulty.toUpperCase()) { // Sesuaikan parameter berdasarkan tingkat kesulitan
                    case "EASY": // Mode Mudah: jarak renggang, hanya beat terkuat
                        minGapMs = 620;
                        sensitivity = 1.65;
                        break;
                    case "NORMAL": // Mode Normal: jarak dan sensitivitas seimbang
                        minGapMs = 430;
                        sensitivity = 1.45;
                        break;
                    case "HARD": // Mode Sulit: jarak lebih rapat, lebih sensitif
                        minGapMs = 290;
                        sensitivity = 1.30;
                        break;
                    case "INSANE": // Mode Insane: sangat rapat dan sangat sensitif
                        minGapMs = 190;
                        sensitivity = 1.18;
                        break;
                    default: // Default fallback ke parameter NORMAL
                        minGapMs = 430;
                        sensitivity = 1.45;
                }

                // Adaptive Threshold + Local Peak Picking
                int historyRadius = 25; // ±0.5 detik di sekitar frame (25 x 20ms)
                long lastBeatMs = -minGapMs; // Waktu beat terakhir yang tercatat
                double minNoiseFloor = 0.008; // Ambang batas minimal agar bagian hening tidak terdeteksi

                for (int i = 2; i < n - 2; i++) { // Iterasi setiap titik flux (kecuali 2 ujung)
                    // Pastikan titik ini adalah puncak lokal (lebih tinggi dari tetangganya)
                    if (flux[i] < minNoiseFloor || flux[i] <= flux[i - 1] || flux[i] < flux[i + 1]) {
                        continue; // Lewati jika terlalu pelan atau bukan puncak lokal
                    }

                    // Hitung rata-rata flux lokal
                    int start = Math.max(0, i - historyRadius); // Batas awal jendela rata-rata lokal
                    int end = Math.min(n - 1, i + historyRadius); // Batas akhir jendela rata-rata lokal
                    double localAvg = 0.0; // Akumulator rata-rata flux lokal
                    for (int j = start; j <= end; j++) { // Jumlahkan seluruh flux di sekitar titik i
                        localAvg += flux[j];
                    }
                    localAvg /= (end - start + 1); // Bagi dengan jumlah elemen untuk dapat rata-rata

                    // Jika lonjakan bass melewati threshold adaptif -> catat sebagai beat!
                    if (flux[i] > localAvg * sensitivity) { // Cek apakah puncak melampaui batas adaptif
                        long timeMs = Math.round(i * 20.0); // Konversi indeks jendela ke milidetik (20ms/jendela)
                        // Mulai munculkan lingkaran setelah 1.2 detik agar pemain sempat siap
                        if (timeMs >= 1200 && (timeMs - lastBeatMs) >= minGapMs) { // Cek jeda awal dan jarak minimal antar beat
                            beats.add(timeMs); // Simpan timestamp beat ke dalam list
                            lastBeatMs = timeMs; // Perbarui waktu beat terakhir
                        }
                    }
                }
            }
        } catch (Exception e) { // Tangkap error jika gagal membaca/decode file WAV
            System.err.println("BeatDetector gagal membaca WAV: " + e.getMessage()); // Cetak pesan error ke konsol
        }

        return beats; // Kembalikan daftar lengkap timestamp beat
    }
}