/*
 * Atribusi AI:
 * Kode ini dibuat dengan bantuan AI (Gemini) dalam perancangan antarmuka utama Java Swing (GamePanel),
 * meliputi manajemen state game, game loop (~120 FPS), rendering visual neon (partikel, ripple, jejak kursor),
 * sinkronisasi gameplay dan penilaian skor/akurasi, serta event handling mouse dan keyboard.
 */
package view;

import audio.AudioManager; // Import pengelola audio Singleton
import controller.GameController; // Import pengontrol logika game dan database
import exception.AudioLoadException; // Import custom exception error audio
import exception.DatabaseOperationException; // Import custom exception error database
import exception.InvalidPlayerNameException; // Import custom exception validasi nama
import model.*; // Import seluruh kelas model (HitObject, HitCircle, BonusCircle, SongInfo, ScoreRecord)

import javax.swing.*; // Import komponen Java Swing (JPanel, Timer, SwingWorker, JOptionPane)
import java.awt.*; // Import komponen grafis AWT (Graphics2D, Color, Font, Dimension, Point)
import java.awt.event.*; // Import listener event (Action, Mouse, MouseMotion, Key)
import java.io.IOException; // Import exception untuk error ekspor file CSV
import java.util.*; // Import koleksi utilitas (ArrayList, LinkedList)
import java.util.List; // Import interface List secara eksplisit agar tidak bentrok dengan java.awt.List

public class GamePanel extends JPanel implements ActionListener, MouseListener, MouseMotionListener, KeyListener { // Panel utama game yang menangani render dan input
    private enum State { START, SONG_SELECT, LOADING, PLAYING, RESULT, LEADERBOARD } // Daftar seluruh status layar/halaman game

    private State currentState = State.START; // Status layar aktif saat pertama dibuka
    private final SongInfo[] songs = SongInfo.getSongList(); // Daftar 10 lagu bawaan dari SongInfo
    private SongInfo selectedSong; // Menyimpan lagu yang sedang dipilih/dimainkan
    private final List<HitObject> hitObjects = new ArrayList<>(); // Daftar lingkaran target pada lagu aktif
    private final List<HitEffect> effects = new ArrayList<>(); // Daftar teks efek penilaian (300/100/50/MISS)
    private final List<Ripple> ripples = new ArrayList<>(); // Daftar efek gelombang lingkaran saat hit
    private final List<Particle> particles = new ArrayList<>(); // Daftar partikel ledakan neon saat hit
    private final LinkedList<Point> cursorTrail = new LinkedList<>(); // Menyimpan jejak posisi kursor mouse

    private final GameController controller = new GameController(); // Instansiasi controller utama
    private List<ScoreRecord> leaderboardRaw = new ArrayList<>(); // Data mentah leaderboard dari database
    private List<ScoreRecord> leaderboardView = new ArrayList<>(); // Data leaderboard setelah difilter dan diurutkan
    private final String[] filters = {"ALL", "EASY", "NORMAL", "HARD", "INSANE"}; // Pilihan filter tingkat kesulitan
    private int filterIndex = 0; // Indeks filter yang sedang aktif

    private SwingWorker<List<Long>, Void> activeBeatWorker; // Referensi worker deteksi beat agar bisa dibatalkan
    private final javax.swing.Timer gameTimer; // Timer game loop untuk update logika dan repaint
    private long startTimeMs; // Timestamp mulai lagu (fallback jika mode MIDI)
    private long currentSongDurationMs; // Total durasi lagu yang sedang dimainkan (ms)
    private long liveOffsetMs = 0; // Offset sinkronisasi beat yang bisa diatur langsung saat main
    private int lastBeatPlayed = -1; // Melacak indeks beat terakhir untuk denyut background & MIDI
    private int mouseX = 460, mouseY = 320; // Koordinat kursor mouse saat ini
    private int hoveredSongIndex = -1; // Indeks kartu lagu yang sedang disorot kursor (-1 jika tidak ada)
    private float bgPulse = 0f; // Intensitas denyut cahaya background (0.0 - 1.0)
    private float menuAnimAngle = 0f; // Sudut rotasi animasi cincin di layar menu utama

    private String playerName = "Player"; // Nama pemain aktif (default: "Player")
    private String dbStatusMsg = ""; // Pesan status penyimpanan skor ke MySQL di layar hasil

    private int score, combo, maxCombo, count300, count100, count50, countMiss; // Statistik skor dan akurasi permainan
    private double hp = 100.0; // Bar nyawa (HP) pemain dari 0 sampai 100
    private int shakeFrames = 0; // Sisa frame efek layar bergetar saat miss

    private static class HitEffect { // Kelas internal untuk animasi teks melayang (300/100/50/MISS)
        int x, y; // Posisi teks
        String text; // Isi teks penilaian
        Color color; // Warna teks
        int life = 40; // Durasi hidup efek dalam jumlah frame
        HitEffect(int x, int y, String text, Color color) { // Konstruktor HitEffect
            this.x = x; this.y = y; this.text = text; this.color = color; // Inisialisasi posisi, teks, dan warna
        }
    }

    private static class Ripple { // Kelas internal untuk efek cincin meluas saat berhasil klik
        int x, y; // Titik pusat gelombang
        float radius, alpha = 1f; // Jari-jari dan tingkat transparansi
        Color color; // Warna gelombang
        Ripple(int x, int y, Color color) { // Konstruktor Ripple
            this.x = x; this.y = y; this.radius = 36f; this.color = color; // Mulai dari jari-jari lingkaran target
        }
    }

    private static class Particle { // Kelas internal untuk efek percikan partikel neon
        double x, y, vx, vy; // Posisi dan kecepatan gerak partikel (vektor)
        float alpha = 1f; // Tingkat transparansi partikel
        Color color; // Warna partikel
        Particle(int x, int y, Color color) { // Konstruktor Particle
            this.x = x; this.y = y; this.color = color; // Set posisi awal dan warna
            double angle = Math.random() * Math.PI * 2; // Arah lemparan acak (0 - 360 derajat)
            double speed = 2.0 + Math.random() * 5.0; // Kecepatan acak antara 2.0 sampai 7.0
            this.vx = Math.cos(angle) * speed; // Komponen kecepatan horizontal
            this.vy = Math.sin(angle) * speed; // Komponen kecepatan vertikal
        }
    }

    public GamePanel() { // Konstruktor panel utama
        setPreferredSize(new Dimension(920, 640)); // Mengatur ukuran kanvas game 920x640 piksel
        setBackground(new Color(10, 10, 20)); // Warna latar gelap khas tema neon
        setFocusable(true); // Agar panel bisa menerima input keyboard
        addMouseListener(this); // Daftarkan listener klik mouse
        addMouseMotionListener(this); // Daftarkan listener pergerakan mouse
        addKeyListener(this); // Daftarkan listener tombol keyboard

        gameTimer = new javax.swing.Timer(8, this); // Game loop berjalan setiap 8ms (~125 FPS)
        gameTimer.start(); // Mulai jalankan timer
    }

    private void startSong(SongInfo song) { // Mempersiapkan dan memulai permainan untuk lagu terpilih
        this.selectedSong = song; // Simpan lagu yang dipilih
        this.hitObjects.clear(); // Bersihkan objek target dari permainan sebelumnya
        this.effects.clear(); // Bersihkan teks efek sebelumnya
        this.ripples.clear(); // Bersihkan efek gelombang sebelumnya
        this.particles.clear(); // Bersihkan partikel sebelumnya
        score = combo = maxCombo = count300 = count100 = count50 = countMiss = 0; // Reset seluruh statistik skor
        hp = 100.0; // Reset HP penuh
        lastBeatPlayed = -1; // Reset pelacak beat
        liveOffsetMs = song.offsetMs; // Set offset awal sesuai metadata lagu
        dbStatusMsg = ""; // Kosongkan pesan status database

        if (activeBeatWorker != null && !activeBeatWorker.isDone()) { // Jika masih ada analisis beat sebelumnya
            activeBeatWorker.cancel(true); // Batalkan worker lama
        }

        currentState = State.LOADING; // Pindah ke layar loading selama analisis WAV berjalan

        activeBeatWorker = controller.detectBeatsAsync(song, beatTimes -> { // Jalankan deteksi beat di background thread
            AudioManager audio = AudioManager.getInstance(); // Ambil instance Singleton AudioManager
            try {
                audio.startSong(song); // Mulai putar audio lagu
            } catch (AudioLoadException ex) { // Jika WAV rusak/gagal dimuat
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Info Audio", JOptionPane.WARNING_MESSAGE); // Tampilkan peringatan fallback ke MIDI
            }

            currentSongDurationMs = audio.getSongDurationMs(song); // Ambil durasi asli lagu
            buildHitObjects(song, currentSongDurationMs, beatTimes); // Bangun seluruh lingkaran target sesuai daftar beat

            startTimeMs = System.currentTimeMillis(); // Catat waktu mulai untuk fallback MIDI
            currentState = State.PLAYING; // Masuk ke mode gameplay
            requestFocusInWindow(); // Pastikan panel mendapat fokus agar tombol keyboard aktif
        });
    }

    private void buildHitObjects(SongInfo song, long durationMs, List<Long> beatTimes) { // Menyusun pola koordinat dan tipe lingkaran target
        long approachMs = Math.max(600, 1250 - (song.bpm * 3L)); // Kecepatan approach circle menyesuaikan BPM lagu
        int[][] wavePattern = { {180, 220}, {360, 170}, {560, 170}, {740, 220}, {740, 440}, {560, 490}, {360, 490}, {180, 440} }; // Pola koordinat melingkar/gelombang
        int[][] diamondPattern = { {460, 150}, {720, 320}, {460, 500}, {200, 320} }; // Pola koordinat belah ketupat

        if (beatTimes.isEmpty()) { // Fallback jika file WAV tidak ada: buat beat manual berdasarkan BPM
            double beatMs = 60000.0 / song.bpm; // Hitung jeda per ketukan dalam milidetik
            int totalBeats = (int) ((durationMs - 1500) / beatMs); // Hitung total ketukan sepanjang lagu
            for (int b = 4; b < totalBeats - 2; b++) { // Mulai dari beat ke-4 agar pemain siap
                beatTimes.add(Math.round(b * beatMs)); // Tambahkan timestamp beat ke list
            }
        }

        int comboNum = 1; // Nomor urut yang tampil di dalam lingkaran (1-8)
        for (int i = 0; i < beatTimes.size(); i++) { // Iterasi setiap timestamp beat
            long hitTime = beatTimes.get(i); // Ambil waktu target klik
            int[] pos = ((i / 8) % 2 == 0) // Ganti pola posisi setiap 8 ketukan
                    ? wavePattern[i % wavePattern.length] // Gunakan pola wave
                    : diamondPattern[i % diamondPattern.length]; // Gunakan pola diamond

            if (i % 8 == 0) { // Setiap ketukan kelipatan 8 menjadi lingkaran bonus emas (2X)
                hitObjects.add(new BonusCircle(pos[0], pos[1], 36, hitTime, approachMs, comboNum)); // Tambah BonusCircle
            } else { // Ketukan lainnya menjadi lingkaran target normal
                hitObjects.add(new HitCircle(pos[0], pos[1], 36, hitTime, approachMs, comboNum, song.themeColor)); // Tambah HitCircle
            }
            comboNum = (comboNum % 8) + 1; // Naikkan nomor urut 1-8 lalu kembali ke 1
        }
    }

    private void loadLeaderboardData() { // Memuat data leaderboard dari MySQL melalui controller
        try {
            leaderboardRaw = controller.loadTopScores(30); // Ambil 30 skor tertinggi dari database
            leaderboardView = controller.filterAndSortScores(leaderboardRaw, filters[filterIndex]); // Terapkan filter dan pengurutan aktif
        } catch (DatabaseOperationException ex) { // Jika database offline/error
            leaderboardRaw = new ArrayList<>(); // Kosongkan data mentah
            leaderboardView = new ArrayList<>(); // Kosongkan data tampilan
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Database Offline", JOptionPane.WARNING_MESSAGE); // Tampilkan peringatan
        }
    }

    private void spawnHitVisuals(int x, int y, Color c) { // Memunculkan efek gelombang dan 12 partikel di titik klik
        ripples.add(new Ripple(x, y, c)); // Tambah 1 efek gelombang
        for (int i = 0; i < 12; i++) { // Loop 12 kali untuk percikan partikel
            particles.add(new Particle(x, y, c)); // Tambah partikel baru
        }
    }

    private long getSyncedTimeMs() { // Mengambil waktu audio saat ini yang sudah dikoreksi liveOffsetMs
        return AudioManager.getInstance().getSongPositionMs(startTimeMs) - liveOffsetMs; // Kembalikan posisi waktu tersinkronisasi
    }

    private void finishSong() { // Mengakhiri permainan, menghitung hasil, dan menyimpan skor ke MySQL
        AudioManager.getInstance().stopSong(); // Hentikan pemutaran musik
        ScoreRecord rec = new ScoreRecord( // Bungkus statistik akhir ke objek ScoreRecord
            playerName, selectedSong.id, selectedSong.title,
            selectedSong.difficulty, score, maxCombo, getAccuracy(), getGrade()
        );
        dbStatusMsg = "Menyimpan skor ke database..."; // Set pesan proses simpan
        currentState = State.RESULT; // Pindah ke layar hasil
        controller.saveScoreAsync(rec, status -> dbStatusMsg = status); // Simpan skor secara async dan perbarui pesan status
    }

    @Override
    public void actionPerformed(ActionEvent e) { // Dipanggil setiap 8ms oleh gameTimer (Game Loop)
        menuAnimAngle += 0.015f; // Putar sudut animasi cincin di menu utama
        bgPulse = Math.max(0f, bgPulse - 0.03f); // Redupkan efek denyut background secara perlahan

        cursorTrail.addFirst(new Point(mouseX, mouseY)); // Tambahkan posisi kursor terbaru ke depan antrean jejak
        if (cursorTrail.size() > 14) cursorTrail.removeLast(); // Batasi panjang jejak maksimal 14 titik

        if (currentState == State.PLAYING) { // Logika update khusus saat sedang bermain
            long rawElapsed = AudioManager.getInstance().getSongPositionMs(startTimeMs); // Ambil waktu putar mentah
            long elapsed = rawElapsed - liveOffsetMs; // Hitung waktu tersinkronisasi dengan offset

            double beatIntervalMs = 60000.0 / selectedSong.bpm; // Jarak waktu per beat berdasarkan BPM
            int currentBeat = (int) (Math.max(0, elapsed) / beatIntervalMs); // Hitung indeks beat saat ini
            if (currentBeat > lastBeatPlayed) { // Jika masuk ke ketukan baru
                lastBeatPlayed = currentBeat; // Perbarui pelacak beat
                bgPulse = 1.0f; // Picu denyut penuh pada background
                AudioManager.getInstance().playMidiBeat(selectedSong, currentBeat); // Mainkan nada MIDI jika mode non-WAV
            }

            for (HitObject obj : hitObjects) { // Cek seluruh lingkaran yang terlewat batas waktu (+260ms)
                if (!obj.isHit() && !obj.isMissed() && elapsed > obj.getHitTimeMs() + 260) { // Jika belum diklik dan lewat batas
                    obj.setMissed(true); // Tandai sebagai miss
                    registerMiss(obj.getX(), obj.getY()); // Catat penalti miss
                }
            }

            effects.removeIf(ef -> --ef.life <= 0); // Kurangi umur teks efek dan hapus jika habis
            ripples.removeIf(r -> { // Update animasi gelombang meluas dan memudar
                r.radius += 2.6f; // Perbesar jari-jari
                r.alpha -= 0.045f; // Kurangi transparansi
                return r.alpha <= 0f; // Hapus jika sudah transparan penuh
            });
            particles.removeIf(p -> { // Update fisika partikel
                p.x += p.vx; // Geser posisi x
                p.y += p.vy; // Geser posisi y
                p.vx *= 0.95; // Perlambatan gesekan udara horizontal
                p.vy *= 0.95; // Perlambatan gesekan udara vertikal
                p.alpha -= 0.035f; // Kurangi transparansi
                return p.alpha <= 0f; // Hapus jika sudah hilang
            });

            if (shakeFrames > 0) shakeFrames--; // Kurangi durasi getaran layar

            if (hp <= 0 || AudioManager.getInstance().isSongFinished(rawElapsed, currentSongDurationMs)) { // Cek kondisi kalah (HP 0) atau lagu selesai
                finishSong(); // Akhiri permainan
            }
        }
        repaint(); // Gambar ulang seluruh tampilan panel
    }

    private void handleHitAttempt(int x, int y) { // Memproses upaya klik mouse atau tombol Z/X di koordinat (x, y)
        if (currentState != State.PLAYING) return; // Hanya diproses saat bermain
        long elapsed = getSyncedTimeMs(); // Ambil waktu sinkronisasi saat ini

        for (HitObject obj : hitObjects) { // Cek setiap objek target
            if (!obj.isHit() && !obj.isMissed() && obj.isVisible(elapsed) && obj.contains(x, y)) { // Jika target aktif, terlihat, dan terkena klik
                long diff = Math.abs(elapsed - obj.getHitTimeMs()); // Hitung selisih waktu ketepatan klik (ms)
                obj.setHit(true); // Tandai objek sudah diklik
                AudioManager.getInstance().playHitSound(obj.isBonus()); // Mainkan efek suara hit

                if (diff <= 120) { // Zona Perfect (300): selisih <= 120ms
                    count300++; // Tambah hitungan 300
                    combo++; // Tambah kombo
                    score += (300 * obj.getScoreMultiplier()) + (combo * 10); // Tambah skor + bonus kombo
                    hp = Math.min(100, hp + 4); // Pulihkan HP maksimal 100
                    Color c = obj.isBonus() ? new Color(255, 215, 0) : new Color(0, 255, 255); // Warna emas untuk bonus, cyan untuk normal
                    spawnHitVisuals(obj.getX(), obj.getY(), c); // Munculkan efek visual hit
                    effects.add(new HitEffect(obj.getX(), obj.getY(), "300", c)); // Munculkan teks "300"
                } else if (diff <= 195) { // Zona Great (100): selisih <= 195ms
                    count100++; // Tambah hitungan 100
                    combo++; // Tambah kombo
                    score += (100 * obj.getScoreMultiplier()) + (combo * 5); // Tambah skor
                    hp = Math.min(100, hp + 2); // Pulihkan sedikit HP
                    spawnHitVisuals(obj.getX(), obj.getY(), new Color(80, 255, 120)); // Efek visual hijau
                    effects.add(new HitEffect(obj.getX(), obj.getY(), "100", new Color(80, 255, 120))); // Teks "100"
                } else if (diff <= 260) { // Zona Good (50): selisih <= 260ms
                    count50++; // Tambah hitungan 50
                    combo++; // Tambah kombo
                    score += (50 * obj.getScoreMultiplier()); // Tambah skor dasar
                    spawnHitVisuals(obj.getX(), obj.getY(), new Color(255, 200, 50)); // Efek visual kuning
                    effects.add(new HitEffect(obj.getX(), obj.getY(), "50", new Color(255, 200, 50))); // Teks "50"
                } else { // Terlalu cepat/lambat di luar 260ms dianggap miss
                    registerMiss(obj.getX(), obj.getY()); // Catat miss
                }
                if (combo > maxCombo) maxCombo = combo; // Perbarui rekor kombo tertinggi
                return; // Hentikan loop agar satu klik hanya mengenai satu lingkaran
            }
        }
    }

    private void registerMiss(int x, int y) { // Mencatat penalti saat pemain miss
        countMiss++; // Tambah hitungan miss
        combo = 0; // Reset kombo ke 0
        hp = Math.max(0, hp - 10); // Kurangi HP sebesar 10 (minimal 0)
        shakeFrames = 8; // Picu getaran layar selama 8 frame
        AudioManager.getInstance().playMissSound(); // Mainkan suara miss
        effects.add(new HitEffect(x, y, "MISS", new Color(255, 60, 60))); // Munculkan teks "MISS" merah
    }

    private double getAccuracy() { // Menghitung persentase akurasi permainan (0 - 100%)
        int total = count300 + count100 + count50 + countMiss; // Total seluruh objek yang sudah diproses
        if (total == 0) return 100.0; // Default 100% di awal lagu
        return ((count300 * 300.0 + count100 * 100.0 + count50 * 50.0) / (total * 300.0)) * 100.0; // Rumus akurasi berbobot
    }

    private String getGrade() { // Menentukan peringkat (grade) akhir berdasarkan HP dan akurasi
        double acc = getAccuracy(); // Ambil persentase akurasi
        if (hp <= 0) return "F"; // Gagal jika HP habis
        if (acc >= 95 && countMiss == 0) return "S"; // Grade S jika akurasi >= 95% tanpa miss
        if (acc >= 88) return "A"; // Grade A jika >= 88%
        if (acc >= 78) return "B"; // Grade B jika >= 78%
        if (acc >= 65) return "C"; // Grade C jika >= 65%
        return "D"; // Grade D jika di bawah 65%
    }

    @Override
    protected void paintComponent(Graphics g) { // Method utama rendering grafis Swing
        super.paintComponent(g); // Bersihkan kanvas dengan warna background
        Graphics2D g2 = (Graphics2D) g; // Konversi ke Graphics2D untuk fitur grafis lanjutan
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // Aktifkan anti-aliasing agar garis halus
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY); // Prioritaskan kualitas render

        if (shakeFrames > 0) g2.translate((shakeFrames % 2 == 0 ? 4 : -4), 0); // Geser kanvas kiri-kanan saat efek getar aktif

        drawNeonBackground(g2); // Gambar grid dan lingkaran denyut latar belakang

        switch (currentState) { // Pilih tampilan layar sesuai state aktif
            case START: drawStartScreen(g2); break; // Gambar menu utama
            case SONG_SELECT: drawSongSelect(g2); break; // Gambar layar pilih lagu
            case LOADING: drawLoadingScreen(g2); break; // Gambar layar loading
            case PLAYING: drawGameplay(g2); break; // Gambar area permainan dan HUD
            case RESULT: drawResult(g2); break; // Gambar layar hasil akhir
            case LEADERBOARD: drawLeaderboard(g2); break; // Gambar layar leaderboard MySQL
        }

        drawNeonCursor(g2); // Gambar kursor neon dan jejaknya di lapisan paling atas
        Toolkit.getDefaultToolkit().sync(); // Sinkronisasi buffer grafis agar animasi mulus di berbagai OS
    }

    private void drawNeonBackground(Graphics2D g2) { // Menggambar latar grid neon dan lingkaran yang berdenyut
        Color theme = (currentState == State.PLAYING && selectedSong != null) ? selectedSong.themeColor : new Color(0, 220, 255); // Pilih warna tema
        g2.setStroke(new BasicStroke(1f)); // Garis grid tipis
        g2.setColor(new Color(theme.getRed(), theme.getGreen(), theme.getBlue(), 18 + (int) (bgPulse * 22))); // Transparansi grid mengikuti denyut beat
        for (int x = 0; x < getWidth(); x += 50) g2.drawLine(x, 0, x, getHeight()); // Gambar garis vertikal tiap 50px
        for (int y = 0; y < getHeight(); y += 50) g2.drawLine(0, y, getWidth(), y); // Gambar garis horizontal tiap 50px

        int pulseR = 160 + (int) (bgPulse * 35); // Jari-jari lingkaran tengah membesar saat ada beat
        g2.setStroke(new BasicStroke(2f)); // Ketebalan lingkaran tengah
        g2.setColor(new Color(theme.getRed(), theme.getGreen(), theme.getBlue(), 20 + (int) (bgPulse * 40))); // Warna lingkaran tengah
        g2.drawOval(getWidth() / 2 - pulseR, getHeight() / 2 - pulseR, pulseR * 2, pulseR * 2); // Gambar lingkaran di pusat layar
    }

    private void drawNeonButton(Graphics2D g2, int x, int y, int w, int h, String label, Color neonColor) { // Komponen reusable tombol bergaya neon
        boolean hover = inRect(mouseX, mouseY, x, y, w, h); // Cek apakah kursor sedang berada di atas tombol
        if (hover) { // Jika disorot, gambar efek glow luar
            g2.setStroke(new BasicStroke(8f)); // Ketebalan glow
            g2.setColor(new Color(neonColor.getRed(), neonColor.getGreen(), neonColor.getBlue(), 55)); // Warna glow semi-transparan
            g2.drawRoundRect(x, y, w, h, 16, 16); // Gambar glow membulat
        }
        g2.setColor(hover ? new Color(neonColor.getRed(), neonColor.getGreen(), neonColor.getBlue(), 65) : new Color(20, 22, 38, 220)); // Warna isi tombol
        g2.fillRoundRect(x, y, w, h, 16, 16); // Gambar isi tombol
        g2.setStroke(new BasicStroke(hover ? 3f : 1.8f)); // Garis tepi lebih tebal saat hover
        g2.setColor(neonColor); // Warna garis tepi neon
        g2.drawRoundRect(x, y, w, h, 16, 16); // Gambar garis tepi tombol

        g2.setFont(new Font("SansSerif", Font.BOLD, 16)); // Font teks tombol
        g2.setColor(Color.WHITE); // Warna teks putih
        FontMetrics fm = g2.getFontMetrics(); // Ambil metrik font untuk perataan tengah
        g2.drawString(label, x + (w - fm.stringWidth(label)) / 2, y + (h + fm.getAscent()) / 2 - 4); // Gambar label di tengah tombol
    }

    private void drawStartScreen(Graphics2D g2) { // Menggambar halaman menu utama (START)
        int cx = getWidth() / 2, cy = 175; // Titik pusat animasi busur logo
        g2.setStroke(new BasicStroke(3f)); // Ketebalan busur
        g2.setColor(new Color(255, 80, 200, 90)); // Warna busur pink neon
        g2.drawArc(cx - 110, cy - 110, 220, 220, (int) Math.toDegrees(menuAnimAngle), 140); // Busur dalam berputar searah
        g2.setColor(new Color(0, 230, 255, 90)); // Warna busur cyan neon
        g2.drawArc(cx - 130, cy - 130, 260, 260, (int) -Math.toDegrees(menuAnimAngle * 1.3), 160); // Busur luar berputar berlawanan

        g2.setFont(new Font("SansSerif", Font.BOLD, 62)); // Font besar untuk judul game
        String title = "BEATNEONTAP"; // Teks judul
        FontMetrics fm = g2.getFontMetrics(); // Metrik font untuk posisi tengah
        int tx = (getWidth() - fm.stringWidth(title)) / 2; // Koordinat x tengah judul
        g2.setColor(new Color(255, 60, 190, 90)); // Bayangan teks pink neon
        g2.drawString(title, tx + 3, 193); // Gambar bayangan judul
        g2.setColor(new Color(0, 240, 255)); // Warna utama judul cyan
        g2.drawString(title, tx, 190); // Gambar teks judul utama

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15)); // Font subjudul
        g2.setColor(Color.LIGHT_GRAY); // Warna abu-abu terang
        String sub = "Neon Rhythm Game  |  Player: " + playerName; // Menampilkan nama pemain aktif
        g2.drawString(sub, (getWidth() - g2.getFontMetrics().stringWidth(sub)) / 2, 230); // Gambar subjudul di tengah

        drawNeonButton(g2, 310, 285, 300, 54, "START / PILIH LAGU", new Color(0, 230, 255)); // Tombol masuk pilih lagu
        drawNeonButton(g2, 310, 355, 300, 50, "LEADERBOARD", new Color(255, 100, 200)); // Tombol buka leaderboard
        drawNeonButton(g2, 310, 420, 300, 50, "GANTI NAMA PLAYER", new Color(160, 120, 255)); // Tombol ubah nama pemain
        drawNeonButton(g2, 310, 485, 300, 50, "EXIT", new Color(255, 80, 90)); // Tombol keluar aplikasi
    }

    private void drawLoadingScreen(Graphics2D g2) { // Menggambar layar tunggu saat analisis beat WAV berjalan
        g2.setFont(new Font("SansSerif", Font.BOLD, 28)); // Font teks loading
        g2.setColor(new Color(0, 230, 255)); // Warna cyan
        String msg = "Menganalisis Beat Lagu..."; // Pesan loading
        FontMetrics fm = g2.getFontMetrics(); // Metrik font
        g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2); // Gambar tepat di tengah layar
    }

    private void drawSongSelect(Graphics2D g2) { // Menggambar layar pemilihan 10 lagu dalam 2 kolom
        g2.setFont(new Font("SansSerif", Font.BOLD, 34)); // Font judul halaman
        g2.setColor(new Color(0, 230, 255)); // Warna cyan
        g2.drawString("PILIH LAGU (10 TRACKS)", 55, 55); // Teks judul halaman

        g2.setFont(new Font("SansSerif", Font.PLAIN, 14)); // Font panduan kontrol
        g2.setColor(Color.LIGHT_GRAY); // Warna abu-abu terang
        g2.drawString("Klik Mouse atau tekan Z / X saat bermain  |  [ / ] untuk atur Offset Beat", 55, 80); // Panduan singkat tombol

        drawNeonButton(g2, 725, 25, 140, 42, "KEMBALI", new Color(255, 100, 200)); // Tombol kembali ke menu utama

        for (int i = 0; i < songs.length; i++) { // Loop menggambar 10 kartu lagu
            int col = i / 5; // Bagi menjadi 2 kolom (5 lagu per kolom)
            int row = i % 5; // Indeks baris 0-4
            int bx = 55 + col * 420; // Posisi x kartu
            int by = 105 + row * 98; // Posisi y kartu
            SongInfo s = songs[i]; // Ambil metadata lagu ke-i
            boolean hover = (i == hoveredSongIndex); // Cek apakah kartu sedang disorot

            if (hover) { // Efek glow saat kartu disorot
                g2.setStroke(new BasicStroke(7f)); // Ketebalan glow
                g2.setColor(new Color(s.themeColor.getRed(), s.themeColor.getGreen(), s.themeColor.getBlue(), 50)); // Warna glow tema lagu
                g2.drawRoundRect(bx, by, 390, 82, 16, 16); // Gambar glow kartu
            }
            g2.setColor(hover ? new Color(36, 40, 66) : new Color(20, 22, 38, 225)); // Warna latar kartu
            g2.fillRoundRect(bx, by, 390, 82, 16, 16); // Gambar isi kartu
            g2.setColor(s.themeColor); // Warna aksen tema lagu
            g2.fillRoundRect(bx, by, 10, 82, 8, 8); // Garis aksen warna di sisi kiri kartu
            g2.setStroke(new BasicStroke(hover ? 2.5f : 1.2f)); // Ketebalan border kartu
            g2.drawRoundRect(bx, by, 390, 82, 16, 16); // Gambar border kartu

            g2.setFont(new Font("SansSerif", Font.BOLD, 16)); // Font judul lagu
            g2.setColor(Color.WHITE); // Warna putih
            g2.drawString(s.id + ". " + s.title, bx + 22, by + 34); // Tampilkan nomor dan judul lagu

            g2.setFont(new Font("SansSerif", Font.BOLD, 13)); // Font info kesulitan & BPM
            g2.setColor(s.themeColor); // Warna sesuai tema lagu
            g2.drawString(s.difficulty + "  |  " + s.bpm + " BPM  |  FULL SONG", bx + 22, by + 60); // Tampilkan detail lagu
        }
    }

    private void drawGameplay(Graphics2D g2) { // Menggambar seluruh elemen saat permainan berlangsung
        long rawElapsed = AudioManager.getInstance().getSongPositionMs(startTimeMs); // Waktu putar mentah untuk progress bar
        long elapsed = rawElapsed - liveOffsetMs; // Waktu tersinkronisasi untuk objek target

        for (Ripple r : ripples) { // Gambar seluruh efek gelombang aktif
            g2.setStroke(new BasicStroke(3f)); // Ketebalan garis gelombang
            g2.setColor(new Color(r.color.getRed(), r.color.getGreen(), r.color.getBlue(), (int) (r.alpha * 220))); // Warna dengan transparansi
            g2.drawOval((int) (r.x - r.radius), (int) (r.y - r.radius), (int) (r.radius * 2), (int) (r.radius * 2)); // Gambar lingkaran gelombang
        }
        for (Particle p : particles) { // Gambar seluruh partikel aktif
            g2.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), (int) (p.alpha * 255))); // Warna partikel
            g2.fillOval((int) p.x - 3, (int) p.y - 3, 6, 6); // Gambar titik partikel 6x6px
        }
        for (int i = hitObjects.size() - 1; i >= 0; i--) { // Loop mundur agar target yang lebih awal tampil di lapisan paling atas
            HitObject obj = hitObjects.get(i); // Ambil objek target
            if (obj.isVisible(elapsed)) obj.draw(g2, elapsed); // Gambar jika sedang masuk rentang tampil
        }
        for (HitEffect ef : effects) { // Gambar teks penilaian melayang
            g2.setFont(new Font("SansSerif", Font.BOLD, 24)); // Font teks efek
            g2.setColor(new Color(ef.color.getRed(), ef.color.getGreen(), ef.color.getBlue(), Math.min(255, ef.life * 7))); // Memudar seiring sisa umur
            g2.drawString(ef.text, ef.x - 22, ef.y - (40 - ef.life)); // Bergerak naik perlahan
        }

        double songProgress = Math.min(1.0, (double) rawElapsed / Math.max(1, currentSongDurationMs)); // Hitung rasio progres lagu (0.0 - 1.0)
        g2.setColor(new Color(30, 30, 50)); // Warna latar progress bar lagu
        g2.fillRect(0, 0, getWidth(), 6); // Gambar bar latar di tepi paling atas
        g2.setColor(selectedSong.themeColor); // Warna isi progress bar sesuai tema lagu
        g2.fillRect(0, 0, (int) (getWidth() * songProgress), 6); // Gambar isi progress bar

        g2.setColor(new Color(25, 25, 45)); // Warna latar bar HP
        g2.fillRoundRect(20, 20, 240, 18, 10, 10); // Gambar wadah bar HP
        g2.setColor(hp > 35 ? new Color(0, 240, 170) : new Color(255, 60, 80)); // Hijau/cyan jika aman, merah jika HP kritis <= 35
        g2.fillRoundRect(20, 20, (int) (2.4 * hp), 18, 10, 10); // Gambar isi bar HP (maks 240px)

        g2.setFont(new Font("SansSerif", Font.BOLD, 28)); // Font skor
        g2.setColor(Color.WHITE); // Warna putih
        g2.drawString(String.format("%07d", score), 760, 40); // Tampilkan skor 7 digit di pojok kanan atas

        g2.setFont(new Font("SansSerif", Font.PLAIN, 16)); // Font akurasi
        g2.setColor(Color.LIGHT_GRAY); // Warna abu-abu terang
        g2.drawString(String.format("Acc: %.2f%%", getAccuracy()), 785, 64); // Tampilkan persentase akurasi

        g2.setFont(new Font("SansSerif", Font.BOLD, 38)); // Font kombo
        g2.setColor(selectedSong.themeColor); // Warna tema lagu
        g2.drawString(combo + "x", 25, 610); // Tampilkan kombo di pojok kiri bawah

        g2.setFont(new Font("SansSerif", Font.PLAIN, 13)); // Font info status kecil
        g2.setColor(Color.GRAY); // Warna abu-abu
        String audioMode = AudioManager.getInstance().isUsingWav() ? "WAV-AUTO" : "MIDI"; // Indikator mode audio aktif
        g2.drawString(selectedSong.title + " [" + audioMode + "] | Offset: " + liveOffsetMs + "ms ([ / ]) | [ESC: Kembali]", 20, 56); // Info lagu, offset, dan ESC
    }

    private void drawNeonCursor(Graphics2D g2) { // Menggambar kursor bulat neon beserta jejak ekornya
        Color trailColor = (currentState == State.PLAYING && selectedSong != null) ? selectedSong.themeColor : new Color(0, 230, 255); // Warna jejak
        int idx = 0; // Indeks titik jejak
        for (Point pt : cursorTrail) { // Iterasi titik jejak dari terbaru ke terlama
            float ratio = 1f - ((float) idx / cursorTrail.size()); // Rasio mengecil dan memudar
            int r = (int) (10 * ratio); // Jari-jari titik jejak
            if (r > 0) { // Hanya gambar jika jari-jari > 0
                g2.setColor(new Color(trailColor.getRed(), trailColor.getGreen(), trailColor.getBlue(), (int) (ratio * 140))); // Warna transparan
                g2.fillOval(pt.x - r, pt.y - r, r * 2, r * 2); // Gambar bulatan jejak
            }
            idx++; // Lanjut ke titik berikutnya
        }
        g2.setStroke(new BasicStroke(2f)); // Ketebalan cincin kursor utama
        g2.setColor(Color.WHITE); // Warna putih
        g2.drawOval(mouseX - 9, mouseY - 9, 18, 18); // Gambar cincin kursor di posisi mouse saat ini
    }

    private void drawResult(Graphics2D g2) { // Menggambar layar hasil akhir setelah lagu selesai/gagal
        g2.setFont(new Font("SansSerif", Font.BOLD, 36)); // Font judul hasil
        g2.setColor(Color.WHITE); // Warna putih
        g2.drawString("HASIL PERMAINAN", 295, 85); // Teks judul

        g2.setFont(new Font("SansSerif", Font.BOLD, 125)); // Font sangat besar untuk Grade
        g2.setColor(new Color(255, 215, 0)); // Warna emas
        g2.drawString(getGrade(), 640, 295); // Tampilkan Grade akhir (S/A/B/C/D/F)

        g2.setFont(new Font("SansSerif", Font.BOLD, 22)); // Font judul lagu
        g2.setColor(selectedSong.themeColor); // Warna tema lagu
        g2.drawString(selectedSong.title + " (" + selectedSong.difficulty + ")", 140, 165); // Info lagu yang baru dimainkan

        g2.setColor(Color.WHITE); // Warna teks rincian putih
        g2.setFont(new Font("SansSerif", Font.PLAIN, 20)); // Font rincian statistik
        g2.drawString("Player       : " + playerName, 140, 205); // Nama pemain
        g2.drawString("Skor Akhir   : " + score, 140, 240); // Skor total
        g2.drawString("Max Combo    : " + maxCombo + "x", 140, 275); // Kombo maksimal
        g2.drawString(String.format("Akurasi      : %.2f%%", getAccuracy()), 140, 310); // Persentase akurasi
        g2.drawString("300: " + count300 + " | 100: " + count100 + " | 50: " + count50 + " | Miss: " + countMiss, 140, 350); // Rincian hit

        g2.setFont(new Font("SansSerif", Font.ITALIC, 14)); // Font miring untuk status database
        g2.setColor(new Color(120, 255, 160)); // Warna hijau terang
        g2.drawString(dbStatusMsg, 140, 390); // Tampilkan status simpan ke MySQL

        drawNeonButton(g2, 200, 445, 240, 52, "MAIN LAGI", new Color(0, 230, 255)); // Tombol ulangi lagu
        drawNeonButton(g2, 480, 445, 240, 52, "PILIH LAGU", new Color(255, 100, 200)); // Tombol kembali ke daftar lagu
    }

    private void drawLeaderboard(Graphics2D g2) { // Menggambar layar papan peringkat (Leaderboard MySQL)
        g2.setFont(new Font("SansSerif", Font.BOLD, 30)); // Font judul leaderboard
        g2.setColor(new Color(0, 230, 255)); // Warna cyan
        g2.drawString("LEADERBOARD (MySQL)", 55, 55); // Teks judul

        drawNeonButton(g2, 620, 22, 245, 42, "FILTER: " + filters[filterIndex], new Color(255, 215, 0)); // Tombol ganti filter kesulitan

        g2.setFont(new Font("Monospaced", Font.BOLD, 14)); // Font monospaced agar kolom tabel sejajar rapi
        g2.setColor(Color.YELLOW); // Warna kuning untuk header tabel
        g2.drawString(String.format("%-4s %-13s %-24s %-8s %-7s %-6s", "ID", "Player", "Lagu", "Skor", "Acc", "Grade"), 55, 105); // Header kolom

        g2.setFont(new Font("Monospaced", Font.PLAIN, 14)); // Font isi tabel
        g2.setColor(Color.WHITE); // Warna teks putih
        if (leaderboardView.isEmpty()) { // Jika data kosong atau database mati
            g2.drawString("Belum ada data untuk filter ini atau Database MySQL belum aktif.", 160, 260); // Pesan kosong
        } else { // Jika ada data skor
            int y = 138; // Posisi y baris pertama
            int shown = 0; // Penghitung baris tampil (maks 10)
            for (ScoreRecord r : leaderboardView) { // Iterasi daftar skor terurut
                if (shown++ >= 10) break; // Batasi tampilan maksimal 10 baris
                String shortTitle = r.getSongTitle().length() > 22 ? r.getSongTitle().substring(0, 22) : r.getSongTitle(); // Potong judul jika terlalu panjang
                String line = String.format("%-4d %-13s %-24s %-8d %5.1f%%  %-6s", // Format sejajar per kolom
                        r.getId(), r.getPlayerName(), shortTitle, r.getScore(), r.getAccuracy(), r.getGrade());
                g2.drawString(line, 55, y); // Gambar baris data
                y += 34; // Geser ke baris berikutnya
            }
        }

        drawNeonButton(g2, 55,  540, 185, 46, "EXPORT CSV", new Color(0, 230, 150)); // Tombol ekspor ke CSV
        drawNeonButton(g2, 260, 540, 185, 46, "EDIT NAMA",  new Color(160, 120, 255)); // Tombol update nama (CRUD)
        drawNeonButton(g2, 465, 540, 185, 46, "HAPUS SKOR", new Color(255, 80, 90)); // Tombol hapus skor (CRUD)
        drawNeonButton(g2, 670, 540, 195, 46, "KEMBALI",    new Color(255, 100, 200)); // Tombol kembali ke menu utama
    }

    private boolean inRect(int mx, int my, int x, int y, int w, int h) { // Helper untuk mengecek apakah titik (mx, my) berada di dalam persegi panjang
        return mx >= x && mx <= x + w && my >= y && my <= y + h; // Kembalikan true jika di dalam batas tombol
    }

    @Override
    public void mousePressed(MouseEvent e) { // Menangani seluruh interaksi klik mouse berdasarkan state aktif
        int mx = e.getX(), my = e.getY(); // Ambil koordinat klik mouse
        if (currentState == State.START) { // Aksi tombol di menu utama
            if (inRect(mx, my, 310, 285, 300, 54)) { // Klik START / PILIH LAGU
                currentState = State.SONG_SELECT; // Pindah ke layar pilih lagu
            } else if (inRect(mx, my, 310, 355, 300, 50)) { // Klik LEADERBOARD
                loadLeaderboardData(); // Muat data terbaru dari MySQL
                currentState = State.LEADERBOARD; // Pindah ke layar leaderboard
            } else if (inRect(mx, my, 310, 420, 300, 50)) { // Klik GANTI NAMA PLAYER
                String input = JOptionPane.showInputDialog(this, "Masukkan Nama Player (2-20 karakter):", playerName); // Tampilkan dialog input nama
                if (input != null) { // Jika tidak menekan Cancel
                    try {
                        playerName = controller.validatePlayerName(input); // Validasi dan simpan nama baru
                    } catch (InvalidPlayerNameException ex) { // Jika validasi gagal
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Nama", JOptionPane.WARNING_MESSAGE); // Tampilkan pesan error
                    }
                }
            } else if (inRect(mx, my, 310, 485, 300, 50)) { // Klik EXIT
                System.exit(0); // Tutup aplikasi
            }
        } else if (currentState == State.SONG_SELECT) { // Aksi klik di layar pilih lagu
            if (inRect(mx, my, 725, 25, 140, 42)) { // Klik tombol KEMBALI
                currentState = State.START; // Kembali ke menu utama
            } else if (hoveredSongIndex >= 0) { // Jika mengklik salah satu kartu lagu
                startSong(songs[hoveredSongIndex]); // Mulai lagu yang diklik
            }
        } else if (currentState == State.PLAYING) { // Aksi klik saat bermain
            handleHitAttempt(mx, my); // Proses klik terhadap lingkaran target
        } else if (currentState == State.RESULT) { // Aksi tombol di layar hasil
            if (inRect(mx, my, 200, 445, 240, 52)) startSong(selectedSong); // Klik MAIN LAGI
            else if (inRect(mx, my, 480, 445, 240, 52)) currentState = State.SONG_SELECT; // Klik PILIH LAGU
        } else if (currentState == State.LEADERBOARD) { // Aksi tombol di layar leaderboard
            if (inRect(mx, my, 620, 22, 245, 42)) { // Klik tombol FILTER
                filterIndex = (filterIndex + 1) % filters.length; // Geser ke filter kesulitan berikutnya
                leaderboardView = controller.filterAndSortScores(leaderboardRaw, filters[filterIndex]); // Perbarui tampilan tabel
            } else if (inRect(mx, my, 55, 540, 185, 46)) { // Klik EXPORT CSV
                try {
                    controller.exportLeaderboardToCSV(leaderboardView, "leaderboard_export.csv"); // Ekspor tabel ke CSV
                    JOptionPane.showMessageDialog(this, "Berhasil ekspor ke leaderboard_export.csv!"); // Notifikasi sukses
                } catch (IOException ex) { // Jika gagal tulis file
                    JOptionPane.showMessageDialog(this, "Gagal ekspor CSV: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); // Pesan error
                }
            } else if (inRect(mx, my, 260, 540, 185, 46)) { // Klik EDIT NAMA (Update CRUD)
                String idStr = JOptionPane.showInputDialog(this, "Masukkan ID skor yang ingin diubah namanya:"); // Minta input ID
                if (idStr != null && !idStr.trim().isEmpty()) { // Jika ID diisi
                    String newName = JOptionPane.showInputDialog(this, "Masukkan nama pemain baru:"); // Minta input nama baru
                    try {
                        int id = Integer.parseInt(idStr.trim()); // Konversi ID ke integer
                        String validName = controller.validatePlayerName(newName); // Validasi nama baru
                        controller.updatePlayerName(id, validName); // Update ke database MySQL
                        loadLeaderboardData(); // Muat ulang tabel leaderboard
                        JOptionPane.showMessageDialog(this, "Nama berhasil diperbarui!"); // Notifikasi sukses
                    } catch (NumberFormatException ex) { // Jika ID bukan angka
                        JOptionPane.showMessageDialog(this, "ID harus berupa angka!", "Input Salah", JOptionPane.WARNING_MESSAGE);
                    } catch (InvalidPlayerNameException | DatabaseOperationException ex) { // Jika nama tidak valid atau DB error
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
                    }
                }
            } else if (inRect(mx, my, 465, 540, 185, 46)) { // Klik HAPUS SKOR (Delete CRUD)
                String idStr = JOptionPane.showInputDialog(this, "Masukkan ID skor yang ingin dihapus:"); // Minta input ID
                if (idStr != null && !idStr.trim().isEmpty()) { // Jika ID diisi
                    try {
                        int id = Integer.parseInt(idStr.trim()); // Konversi ID ke integer
                        controller.deleteScore(id); // Hapus dari database MySQL
                        loadLeaderboardData(); // Muat ulang tabel leaderboard
                        JOptionPane.showMessageDialog(this, "Data skor berhasil dihapus!"); // Notifikasi sukses
                    } catch (NumberFormatException ex) { // Jika ID bukan angka
                        JOptionPane.showMessageDialog(this, "ID harus berupa angka!", "Input Salah", JOptionPane.WARNING_MESSAGE);
                    } catch (DatabaseOperationException ex) { // Jika DB error
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
                    }
                }
            } else if (inRect(mx, my, 670, 540, 195, 46)) { // Klik KEMBALI
                currentState = State.START; // Kembali ke menu utama
            }
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) { // Melacak pergerakan kursor dan efek hover pada kartu lagu
        mouseX = e.getX(); // Perbarui koordinat x kursor
        mouseY = e.getY(); // Perbarui koordinat y kursor
        if (currentState == State.SONG_SELECT) { // Cek hover kartu lagu saat di layar pilih lagu
            hoveredSongIndex = -1; // Reset indeks hover
            for (int i = 0; i < songs.length; i++) { // Periksa ke-10 area kartu lagu
                int bx = 55 + (i / 5) * 420; // Posisi x kartu
                int by = 105 + (i % 5) * 98; // Posisi y kartu
                if (inRect(mouseX, mouseY, bx, by, 390, 82)) { // Jika kursor di dalam kartu ke-i
                    hoveredSongIndex = i; // Simpan indeks lagu yang disorot
                    break; // Hentikan pencarian
                }
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) { // Menangani input tombol keyboard saat bermain
        if (currentState == State.PLAYING) { // Hanya aktif saat state PLAYING
            if (e.getKeyCode() == KeyEvent.VK_Z || e.getKeyCode() == KeyEvent.VK_X) { // Tombol Z atau X sebagai alternatif klik mouse
                handleHitAttempt(mouseX, mouseY); // Proses hit di posisi kursor saat ini
            } else if (e.getKeyCode() == KeyEvent.VK_OPEN_BRACKET || e.getKeyCode() == KeyEvent.VK_MINUS) { // Tombol [ atau -
                liveOffsetMs -= 25; // Kurangi offset beat sebesar 25ms
            } else if (e.getKeyCode() == KeyEvent.VK_CLOSE_BRACKET || e.getKeyCode() == KeyEvent.VK_EQUALS) { // Tombol ] atau =
                liveOffsetMs += 25; // Tambah offset beat sebesar 25ms
            } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) { // Tombol ESC untuk batal/keluar dari lagu
                AudioManager.getInstance().stopSong(); // Hentikan musik
                currentState = State.SONG_SELECT; // Kembali ke layar pilih lagu
            }
        }
    }

    @Override public void mouseClicked(MouseEvent e) {} // Tidak digunakan (aksi klik ditangani di mousePressed)
    @Override public void mouseReleased(MouseEvent e) {} // Tidak digunakan
    @Override public void mouseEntered(MouseEvent e) {} // Tidak digunakan
    @Override public void mouseExited(MouseEvent e) {} // Tidak digunakan
    @Override public void mouseDragged(MouseEvent e) { mouseMoved(e); } // Teruskan drag mouse ke mouseMoved agar kursor tetap bergerak mulus
    @Override public void keyTyped(KeyEvent e) {} // Tidak digunakan
    @Override public void keyReleased(KeyEvent e) {} // Tidak digunakan
}