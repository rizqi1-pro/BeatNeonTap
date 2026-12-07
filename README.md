# BeatNeonTap — Game Rhythm 2D Neon Berbasis Java Swing & MySQL

**Proyek Mandiri Pemrograman Berorientasi Objek II (PLMKB301 / PLMKK308)**  
**Nama:** Muhammad Rizqi Ardiansyah  
**NIM:** 2505181095  
**Program Studi:** D-4 Teknologi Rekayasa Perangkat Lunak — Politeknik Negeri Medan  
**Dosen Pengampu:** Indri Sulistianingsih, S.Kom., M.Kom.

---

## 1. Deskripsi
**BeatNeonTap** adalah aplikasi game 2D *rhythm* bertema neon berbasis desktop Java (Swing dan Java 2D) yang terintegrasi dengan basis data MySQL untuk mencatat riwayat permainan serta papan peringkat (*leaderboard*) skor tertinggi.

Dalam pengembangan game *rhythm* interaktif menggunakan Java Swing, sinkronisasi ketukan (*beat*) dengan audio durasi penuh, pencampuran logika permainan dengan akses basis data, serta *rendering* grafis yang kaku sering menjadi kendala utama. **BeatNeonTap** mengatasi permasalahan tersebut dengan memisahkan arsitektur aplikasi ke dalam 5 *package* terstruktur (`main`, `model`, `audio`, `dao`, dan `view`), menerapkan deteksi puncak energi gelombang suara (*Auto Beat Detector*) langsung dari berkas audio `.wav`, menjalankan *game loop* halus ~120 FPS dengan efek visual neon berlapis, serta memisahkan akses basis data MySQL melalui *DAO Pattern* yang tetap aman berjalan dalam mode *offline* apabila layanan MySQL belum aktif.

---

## 2. Fitur
- **Menu Utama, Pemilihan Lagu & Navigasi Lengkap (`GamePanel` & `Main`):** Layar awal bertema *cyber-neon* dengan animasi cincin berputar dan tombol `START / PILIH LAGU`, `LEADERBOARD`, `GANTI NAMA PLAYER`, serta `EXIT`. Halaman pemilihan lagu menyediakan **10 pilihan lagu** dengan 4 tingkat kesulitan (`EASY`, `NORMAL`, `HARD`, `INSANE`) dan tema warna neon yang berbeda pada setiap lagu.
- **Target Klik Polimorfik (`HitObject`, `HitCircle`, `BonusCircle`):** Mengimplementasikan *abstract class* `HitObject` dengan enkapsulasi penuh (*getter/setter*) yang diturunkan menjadi dua jenis objek target:
  - **Lingkaran Standar (`HitCircle`):** Target klik utama bernomor urut dengan *approach circle* yang mengecil mengikuti ketukan dan efek *fade-in* neon berlapis.
  - **Lingkaran Bonus (`BonusCircle`):** Target khusus berwarna emas neon (`2X`) yang memberikan pengali skor dua kali lipat dan efek suara berbeda saat berhasil diklik.
- **Sistem Audio Hybrid & Auto Beat Detector (`AudioManager` & `BeatDetector`):**
  - Menerapkan **Singleton Pattern** pada `AudioManager` untuk mengelola pemutaran lagu durasi penuh (*full song*) berformat `.wav` sekaligus *fallback* otomatis ke melodi *MIDI Synthesizer* bawaan Java apabila berkas `.wav` belum tersedia di folder `audio/`.
  - `BeatDetector` menganalisis langsung data gelombang suara (PCM 16-bit) dari berkas `.wav` untuk mendeteksi waktu hentakan ketukan asli lagu secara otomatis.
- **Gameplay Responsif, Penilaian Akurasi & Live Offset (`GamePanel`):** Mendukung kontrol klik kiri mouse maupun tombol keyboard (`Z` / `X`) agar responsif pada tempo cepat, tombol `[` / `]` (atau `-` / `+`) untuk mengatur *live offset* ketukan (±25 ms) secara langsung saat bermain, sistem penilaian ketepatan (`300`, `100`, `50`, `MISS`), *combo*, *HP bar*, persentase akurasi, serta penentuan *grade* akhir (`S`, `A`, `B`, `C`, `D`, `F`).
- **Grafis Neon 120 FPS & Efek Partikel (`GamePanel`, `HitCircle`, `BonusCircle`):** Menampilkan latar belakang *cyber-grid* yang berdenyut mengikuti BPM, *outer glow* neon berlapis, efek *ripple* (gelombang kejut) dan ledakan partikel saat target diklik, *cursor trail* bercahaya, *progress bar* lagu, serta efek *screen shake* saat *Miss*.
- **Pencatatan Skor & Papan Peringkat MySQL (`DatabaseConnection`, `ScoreDAO`, `ScoreRecord`):** Menerapkan **DAO Pattern** dengan `PreparedStatement` untuk menyimpan hasil permainan (nama pemain, judul lagu, *difficulty*, skor, *max combo*, akurasi, dan *grade*) secara otomatis ke basis data MySQL (`osu_game_db`) serta menampilkan **Top 10 Leaderboard** langsung di dalam aplikasi.

---

## 3. Cara Menjalankan

### Prasyarat
- Java Development Kit (JDK) 17 atau lebih baru.
- MySQL / MariaDB (misalnya melalui XAMPP).
- MySQL Connector/J (`mysql-connector-j-*.jar`).
- Apache NetBeans IDE (untuk menjalankan dari kode sumber).

### Langkah Instalasi & Eksekusi
1. **Siapkan Basis Data:**
   - Jalankan layanan **Apache** dan **MySQL** pada XAMPP Control Panel.
   - Buka `http://localhost/phpmyadmin`, lalu *import* berkas `database/osu_game_db.sql` untuk membuat basis data `osu_game_db`, tabel `scores`, beserta data contoh.
   - Konfigurasi koneksi default berada di kelas `dao.DatabaseConnection` (`localhost:3306`, database `osu_game_db`, user `root`, password kosong).
2. **Siapkan Berkas Lagu (Opsional):**
   - Letakkan berkas lagu berformat `.wav` (PCM 16-bit) di dalam folder `audio/` (sejajar dengan folder `src/`) dengan penamaan `lagu1.wav` hingga `lagu10.wav`.
   - Jika folder `audio/` kosong, aplikasi tetap dapat dimainkan menggunakan melodi MIDI bawaan secara otomatis.
3. **Menjalankan dari Kode Sumber (Apache NetBeans):**
   - Buka proyek **BeatNeonTap** di Apache NetBeans.
   - Pastikan library `mysql-connector-j-*.jar` sudah ditambahkan pada **Properties > Libraries**.
   - Jalankan kelas utama `src/main/Main.java` (`Shift + F6`).
4. **Menjalankan dari Berkas Rilis (`.jar`):**
   - Bangun proyek melalui NetBeans (**Clean and Build**) untuk menghasilkan berkas `.jar` di folder `dist/`.
   - Jalankan perintah berikut melalui terminal / Command Prompt:
     ```bash
     java -jar BeatNeonTap.jar
     ```
