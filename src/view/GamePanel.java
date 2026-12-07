package view;

import audio.AudioManager;
import controller.GameController;
import exception.AudioLoadException;
import exception.DatabaseOperationException;
import exception.InvalidPlayerNameException;
import model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel implements ActionListener, MouseListener, MouseMotionListener, KeyListener {
    private enum State { START, SONG_SELECT, LOADING, PLAYING, RESULT, LEADERBOARD }

    private State currentState = State.START;
    private final SongInfo[] songs = SongInfo.getSongList();
    private SongInfo selectedSong;
    private final List<HitObject> hitObjects = new ArrayList<>();
    private final List<HitEffect> effects = new ArrayList<>();
    private final List<Ripple> ripples = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final LinkedList<Point> cursorTrail = new LinkedList<>();

    private final GameController controller = new GameController();
    private List<ScoreRecord> leaderboardRaw = new ArrayList<>();
    private List<ScoreRecord> leaderboardView = new ArrayList<>();
    private final String[] filters = {"ALL", "EASY", "NORMAL", "HARD", "INSANE"};
    private int filterIndex = 0;

    private SwingWorker<List<Long>, Void> activeBeatWorker;
    private final javax.swing.Timer gameTimer;
    private long startTimeMs;
    private long currentSongDurationMs;
    private long liveOffsetMs = 0;
    private int lastBeatPlayed = -1;
    private int mouseX = 460, mouseY = 320;
    private int hoveredSongIndex = -1;
    private float bgPulse = 0f;
    private float menuAnimAngle = 0f;

    private String playerName = "Player";
    private String dbStatusMsg = "";

    private int score, combo, maxCombo, count300, count100, count50, countMiss;
    private double hp = 100.0;
    private int shakeFrames = 0;

    private static class HitEffect {
        int x, y;
        String text;
        Color color;
        int life = 40;
        HitEffect(int x, int y, String text, Color color) {
            this.x = x; this.y = y; this.text = text; this.color = color;
        }
    }

    private static class Ripple {
        int x, y;
        float radius, alpha = 1f;
        Color color;
        Ripple(int x, int y, Color color) {
            this.x = x; this.y = y; this.radius = 36f; this.color = color;
        }
    }

    private static class Particle {
        double x, y, vx, vy;
        float alpha = 1f;
        Color color;
        Particle(int x, int y, Color color) {
            this.x = x; this.y = y; this.color = color;
            double angle = Math.random() * Math.PI * 2;
            double speed = 2.0 + Math.random() * 5.0;
            this.vx = Math.cos(angle) * speed;
            this.vy = Math.sin(angle) * speed;
        }
    }

    public GamePanel() {
        setPreferredSize(new Dimension(920, 640));
        setBackground(new Color(10, 10, 20));
        setFocusable(true);
        addMouseListener(this);
        addMouseMotionListener(this);
        addKeyListener(this);

        gameTimer = new javax.swing.Timer(8, this);
        gameTimer.start();
    }

    private void startSong(SongInfo song) {
        this.selectedSong = song;
        this.hitObjects.clear();
        this.effects.clear();
        this.ripples.clear();
        this.particles.clear();
        score = combo = maxCombo = count300 = count100 = count50 = countMiss = 0;
        hp = 100.0;
        lastBeatPlayed = -1;
        liveOffsetMs = song.offsetMs;
        dbStatusMsg = "";

        if (activeBeatWorker != null && !activeBeatWorker.isDone()) {
            activeBeatWorker.cancel(true);
        }

        currentState = State.LOADING;

        activeBeatWorker = controller.detectBeatsAsync(song, beatTimes -> {
            AudioManager audio = AudioManager.getInstance();
            try {
                audio.startSong(song);
            } catch (AudioLoadException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Info Audio", JOptionPane.WARNING_MESSAGE);
            }

            currentSongDurationMs = audio.getSongDurationMs(song);
            buildHitObjects(song, currentSongDurationMs, beatTimes);

            startTimeMs = System.currentTimeMillis();
            currentState = State.PLAYING;
            requestFocusInWindow();
        });
    }

    private void buildHitObjects(SongInfo song, long durationMs, List<Long> beatTimes) {
        long approachMs = Math.max(600, 1250 - (song.bpm * 3L));
        int[][] wavePattern = { {180, 220}, {360, 170}, {560, 170}, {740, 220}, {740, 440}, {560, 490}, {360, 490}, {180, 440} };
        int[][] diamondPattern = { {460, 150}, {720, 320}, {460, 500}, {200, 320} };

        if (beatTimes.isEmpty()) {
            double beatMs = 60000.0 / song.bpm;
            int totalBeats = (int) ((durationMs - 1500) / beatMs);
            for (int b = 4; b < totalBeats - 2; b++) {
                beatTimes.add(Math.round(b * beatMs));
            }
        }

        int comboNum = 1;
        for (int i = 0; i < beatTimes.size(); i++) {
            long hitTime = beatTimes.get(i);
            int[] pos = ((i / 8) % 2 == 0)
                    ? wavePattern[i % wavePattern.length]
                    : diamondPattern[i % diamondPattern.length];

            if (i % 8 == 0) {
                hitObjects.add(new BonusCircle(pos[0], pos[1], 36, hitTime, approachMs, comboNum));
            } else {
                hitObjects.add(new HitCircle(pos[0], pos[1], 36, hitTime, approachMs, comboNum, song.themeColor));
            }
            comboNum = (comboNum % 8) + 1;
        }
    }

    private void loadLeaderboardData() {
        try {
            leaderboardRaw = controller.loadTopScores(30);
            leaderboardView = controller.filterAndSortScores(leaderboardRaw, filters[filterIndex]);
        } catch (DatabaseOperationException ex) {
            leaderboardRaw = new ArrayList<>();
            leaderboardView = new ArrayList<>();
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Database Offline", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void spawnHitVisuals(int x, int y, Color c) {
        ripples.add(new Ripple(x, y, c));
        for (int i = 0; i < 12; i++) {
            particles.add(new Particle(x, y, c));
        }
    }

    private long getSyncedTimeMs() {
        return AudioManager.getInstance().getSongPositionMs(startTimeMs) - liveOffsetMs;
    }

    private void finishSong() {
        AudioManager.getInstance().stopSong();
        ScoreRecord rec = new ScoreRecord(
            playerName, selectedSong.id, selectedSong.title,
            selectedSong.difficulty, score, maxCombo, getAccuracy(), getGrade()
        );
        dbStatusMsg = "Menyimpan skor ke database...";
        currentState = State.RESULT;
        controller.saveScoreAsync(rec, status -> dbStatusMsg = status);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        menuAnimAngle += 0.015f;
        bgPulse = Math.max(0f, bgPulse - 0.03f);

        cursorTrail.addFirst(new Point(mouseX, mouseY));
        if (cursorTrail.size() > 14) cursorTrail.removeLast();

        if (currentState == State.PLAYING) {
            long rawElapsed = AudioManager.getInstance().getSongPositionMs(startTimeMs);
            long elapsed = rawElapsed - liveOffsetMs;

            double beatIntervalMs = 60000.0 / selectedSong.bpm;
            int currentBeat = (int) (Math.max(0, elapsed) / beatIntervalMs);
            if (currentBeat > lastBeatPlayed) {
                lastBeatPlayed = currentBeat;
                bgPulse = 1.0f;
                AudioManager.getInstance().playMidiBeat(selectedSong, currentBeat);
            }

            for (HitObject obj : hitObjects) {
                if (!obj.isHit() && !obj.isMissed() && elapsed > obj.getHitTimeMs() + 260) {
                    obj.setMissed(true);
                    registerMiss(obj.getX(), obj.getY());
                }
            }

            effects.removeIf(ef -> --ef.life <= 0);
            ripples.removeIf(r -> {
                r.radius += 2.6f;
                r.alpha -= 0.045f;
                return r.alpha <= 0f;
            });
            particles.removeIf(p -> {
                p.x += p.vx;
                p.y += p.vy;
                p.vx *= 0.95;
                p.vy *= 0.95;
                p.alpha -= 0.035f;
                return p.alpha <= 0f;
            });

            if (shakeFrames > 0) shakeFrames--;

            if (hp <= 0 || AudioManager.getInstance().isSongFinished(rawElapsed, currentSongDurationMs)) {
                finishSong();
            }
        }
        repaint();
    }

    private void handleHitAttempt(int x, int y) {
        if (currentState != State.PLAYING) return;
        long elapsed = getSyncedTimeMs();

        for (HitObject obj : hitObjects) {
            if (!obj.isHit() && !obj.isMissed() && obj.isVisible(elapsed) && obj.contains(x, y)) {
                long diff = Math.abs(elapsed - obj.getHitTimeMs());
                obj.setHit(true);
                AudioManager.getInstance().playHitSound(obj.isBonus());

                if (diff <= 120) {
                    count300++;
                    combo++;
                    score += (300 * obj.getScoreMultiplier()) + (combo * 10);
                    hp = Math.min(100, hp + 4);
                    Color c = obj.isBonus() ? new Color(255, 215, 0) : new Color(0, 255, 255);
                    spawnHitVisuals(obj.getX(), obj.getY(), c);
                    effects.add(new HitEffect(obj.getX(), obj.getY(), "300", c));
                } else if (diff <= 195) {
                    count100++;
                    combo++;
                    score += (100 * obj.getScoreMultiplier()) + (combo * 5);
                    hp = Math.min(100, hp + 2);
                    spawnHitVisuals(obj.getX(), obj.getY(), new Color(80, 255, 120));
                    effects.add(new HitEffect(obj.getX(), obj.getY(), "100", new Color(80, 255, 120)));
                } else if (diff <= 260) {
                    count50++;
                    combo++;
                    score += (50 * obj.getScoreMultiplier());
                    spawnHitVisuals(obj.getX(), obj.getY(), new Color(255, 200, 50));
                    effects.add(new HitEffect(obj.getX(), obj.getY(), "50", new Color(255, 200, 50)));
                } else {
                    registerMiss(obj.getX(), obj.getY());
                }
                if (combo > maxCombo) maxCombo = combo;
                return;
            }
        }
    }

    private void registerMiss(int x, int y) {
        countMiss++;
        combo = 0;
        hp = Math.max(0, hp - 10);
        shakeFrames = 8;
        AudioManager.getInstance().playMissSound();
        effects.add(new HitEffect(x, y, "MISS", new Color(255, 60, 60)));
    }

    private double getAccuracy() {
        int total = count300 + count100 + count50 + countMiss;
        if (total == 0) return 100.0;
        return ((count300 * 300.0 + count100 * 100.0 + count50 * 50.0) / (total * 300.0)) * 100.0;
    }

    private String getGrade() {
        double acc = getAccuracy();
        if (hp <= 0) return "F";
        if (acc >= 95 && countMiss == 0) return "S";
        if (acc >= 88) return "A";
        if (acc >= 78) return "B";
        if (acc >= 65) return "C";
        return "D";
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        if (shakeFrames > 0) g2.translate((shakeFrames % 2 == 0 ? 4 : -4), 0);

        drawNeonBackground(g2);

        switch (currentState) {
            case START: drawStartScreen(g2); break;
            case SONG_SELECT: drawSongSelect(g2); break;
            case LOADING: drawLoadingScreen(g2); break;
            case PLAYING: drawGameplay(g2); break;
            case RESULT: drawResult(g2); break;
            case LEADERBOARD: drawLeaderboard(g2); break;
        }

        drawNeonCursor(g2);
        Toolkit.getDefaultToolkit().sync();
    }

    private void drawNeonBackground(Graphics2D g2) {
        Color theme = (currentState == State.PLAYING && selectedSong != null) ? selectedSong.themeColor : new Color(0, 220, 255);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(theme.getRed(), theme.getGreen(), theme.getBlue(), 18 + (int) (bgPulse * 22)));
        for (int x = 0; x < getWidth(); x += 50) g2.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += 50) g2.drawLine(0, y, getWidth(), y);

        int pulseR = 160 + (int) (bgPulse * 35);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(new Color(theme.getRed(), theme.getGreen(), theme.getBlue(), 20 + (int) (bgPulse * 40)));
        g2.drawOval(getWidth() / 2 - pulseR, getHeight() / 2 - pulseR, pulseR * 2, pulseR * 2);
    }

    private void drawNeonButton(Graphics2D g2, int x, int y, int w, int h, String label, Color neonColor) {
        boolean hover = inRect(mouseX, mouseY, x, y, w, h);
        if (hover) {
            g2.setStroke(new BasicStroke(8f));
            g2.setColor(new Color(neonColor.getRed(), neonColor.getGreen(), neonColor.getBlue(), 55));
            g2.drawRoundRect(x, y, w, h, 16, 16);
        }
        g2.setColor(hover ? new Color(neonColor.getRed(), neonColor.getGreen(), neonColor.getBlue(), 65) : new Color(20, 22, 38, 220));
        g2.fillRoundRect(x, y, w, h, 16, 16);
        g2.setStroke(new BasicStroke(hover ? 3f : 1.8f));
        g2.setColor(neonColor);
        g2.drawRoundRect(x, y, w, h, 16, 16);

        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, x + (w - fm.stringWidth(label)) / 2, y + (h + fm.getAscent()) / 2 - 4);
    }

    private void drawStartScreen(Graphics2D g2) {
        int cx = getWidth() / 2, cy = 175;
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(255, 80, 200, 90));
        g2.drawArc(cx - 110, cy - 110, 220, 220, (int) Math.toDegrees(menuAnimAngle), 140);
        g2.setColor(new Color(0, 230, 255, 90));
        g2.drawArc(cx - 130, cy - 130, 260, 260, (int) -Math.toDegrees(menuAnimAngle * 1.3), 160);

        g2.setFont(new Font("SansSerif", Font.BOLD, 62));
        String title = "BEATNEONTAP";
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(title)) / 2;
        g2.setColor(new Color(255, 60, 190, 90));
        g2.drawString(title, tx + 3, 193);
        g2.setColor(new Color(0, 240, 255));
        g2.drawString(title, tx, 190);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g2.setColor(Color.LIGHT_GRAY);
        String sub = "Neon Rhythm Game  |  Player: " + playerName;
        g2.drawString(sub, (getWidth() - g2.getFontMetrics().stringWidth(sub)) / 2, 230);

        drawNeonButton(g2, 310, 285, 300, 54, "START / PILIH LAGU", new Color(0, 230, 255));
        drawNeonButton(g2, 310, 355, 300, 50, "LEADERBOARD", new Color(255, 100, 200));
        drawNeonButton(g2, 310, 420, 300, 50, "GANTI NAMA PLAYER", new Color(160, 120, 255));
        drawNeonButton(g2, 310, 485, 300, 50, "EXIT", new Color(255, 80, 90));
    }

    private void drawLoadingScreen(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.setColor(new Color(0, 230, 255));
        String msg = "Menganalisis Beat Lagu...";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
    }

    private void drawSongSelect(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 34));
        g2.setColor(new Color(0, 230, 255));
        g2.drawString("PILIH LAGU (10 TRACKS)", 55, 55);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawString("Klik Mouse atau tekan Z / X saat bermain  |  [ / ] untuk atur Offset Beat", 55, 80);

        drawNeonButton(g2, 725, 25, 140, 42, "KEMBALI", new Color(255, 100, 200));

        for (int i = 0; i < songs.length; i++) {
            int col = i / 5;
            int row = i % 5;
            int bx = 55 + col * 420;
            int by = 105 + row * 98;
            SongInfo s = songs[i];
            boolean hover = (i == hoveredSongIndex);

            if (hover) {
                g2.setStroke(new BasicStroke(7f));
                g2.setColor(new Color(s.themeColor.getRed(), s.themeColor.getGreen(), s.themeColor.getBlue(), 50));
                g2.drawRoundRect(bx, by, 390, 82, 16, 16);
            }
            g2.setColor(hover ? new Color(36, 40, 66) : new Color(20, 22, 38, 225));
            g2.fillRoundRect(bx, by, 390, 82, 16, 16);
            g2.setColor(s.themeColor);
            g2.fillRoundRect(bx, by, 10, 82, 8, 8);
            g2.setStroke(new BasicStroke(hover ? 2.5f : 1.2f));
            g2.drawRoundRect(bx, by, 390, 82, 16, 16);

            g2.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2.setColor(Color.WHITE);
            g2.drawString(s.id + ". " + s.title, bx + 22, by + 34);

            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.setColor(s.themeColor);
            g2.drawString(s.difficulty + "  |  " + s.bpm + " BPM  |  FULL SONG", bx + 22, by + 60);
        }
    }

    private void drawGameplay(Graphics2D g2) {
        long rawElapsed = AudioManager.getInstance().getSongPositionMs(startTimeMs);
        long elapsed = rawElapsed - liveOffsetMs;

        for (Ripple r : ripples) {
            g2.setStroke(new BasicStroke(3f));
            g2.setColor(new Color(r.color.getRed(), r.color.getGreen(), r.color.getBlue(), (int) (r.alpha * 220)));
            g2.drawOval((int) (r.x - r.radius), (int) (r.y - r.radius), (int) (r.radius * 2), (int) (r.radius * 2));
        }
        for (Particle p : particles) {
            g2.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), (int) (p.alpha * 255)));
            g2.fillOval((int) p.x - 3, (int) p.y - 3, 6, 6);
        }
        for (int i = hitObjects.size() - 1; i >= 0; i--) {
            HitObject obj = hitObjects.get(i);
            if (obj.isVisible(elapsed)) obj.draw(g2, elapsed);
        }
        for (HitEffect ef : effects) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 24));
            g2.setColor(new Color(ef.color.getRed(), ef.color.getGreen(), ef.color.getBlue(), Math.min(255, ef.life * 7)));
            g2.drawString(ef.text, ef.x - 22, ef.y - (40 - ef.life));
        }

        double songProgress = Math.min(1.0, (double) rawElapsed / Math.max(1, currentSongDurationMs));
        g2.setColor(new Color(30, 30, 50));
        g2.fillRect(0, 0, getWidth(), 6);
        g2.setColor(selectedSong.themeColor);
        g2.fillRect(0, 0, (int) (getWidth() * songProgress), 6);

        g2.setColor(new Color(25, 25, 45));
        g2.fillRoundRect(20, 20, 240, 18, 10, 10);
        g2.setColor(hp > 35 ? new Color(0, 240, 170) : new Color(255, 60, 80));
        g2.fillRoundRect(20, 20, (int) (2.4 * hp), 18, 10, 10);

        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.setColor(Color.WHITE);
        g2.drawString(String.format("%07d", score), 760, 40);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2.setColor(Color.LIGHT_GRAY);
        g2.drawString(String.format("Acc: %.2f%%", getAccuracy()), 785, 64);

        g2.setFont(new Font("SansSerif", Font.BOLD, 38));
        g2.setColor(selectedSong.themeColor);
        g2.drawString(combo + "x", 25, 610);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2.setColor(Color.GRAY);
        String audioMode = AudioManager.getInstance().isUsingWav() ? "WAV-AUTO" : "MIDI";
        g2.drawString(selectedSong.title + " [" + audioMode + "] | Offset: " + liveOffsetMs + "ms ([ / ]) | [ESC: Kembali]", 20, 56);
    }

    private void drawNeonCursor(Graphics2D g2) {
        Color trailColor = (currentState == State.PLAYING && selectedSong != null) ? selectedSong.themeColor : new Color(0, 230, 255);
        int idx = 0;
        for (Point pt : cursorTrail) {
            float ratio = 1f - ((float) idx / cursorTrail.size());
            int r = (int) (10 * ratio);
            if (r > 0) {
                g2.setColor(new Color(trailColor.getRed(), trailColor.getGreen(), trailColor.getBlue(), (int) (ratio * 140)));
                g2.fillOval(pt.x - r, pt.y - r, r * 2, r * 2);
            }
            idx++;
        }
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Color.WHITE);
        g2.drawOval(mouseX - 9, mouseY - 9, 18, 18);
    }

    private void drawResult(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 36));
        g2.setColor(Color.WHITE);
        g2.drawString("HASIL PERMAINAN", 295, 85);

        g2.setFont(new Font("SansSerif", Font.BOLD, 125));
        g2.setColor(new Color(255, 215, 0));
        g2.drawString(getGrade(), 640, 295);

        g2.setFont(new Font("SansSerif", Font.BOLD, 22));
        g2.setColor(selectedSong.themeColor);
        g2.drawString(selectedSong.title + " (" + selectedSong.difficulty + ")", 140, 165);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g2.drawString("Player       : " + playerName, 140, 205);
        g2.drawString("Skor Akhir   : " + score, 140, 240);
        g2.drawString("Max Combo    : " + maxCombo + "x", 140, 275);
        g2.drawString(String.format("Akurasi      : %.2f%%", getAccuracy()), 140, 310);
        g2.drawString("300: " + count300 + " | 100: " + count100 + " | 50: " + count50 + " | Miss: " + countMiss, 140, 350);

        g2.setFont(new Font("SansSerif", Font.ITALIC, 14));
        g2.setColor(new Color(120, 255, 160));
        g2.drawString(dbStatusMsg, 140, 390);

        drawNeonButton(g2, 200, 445, 240, 52, "MAIN LAGI", new Color(0, 230, 255));
        drawNeonButton(g2, 480, 445, 240, 52, "PILIH LAGU", new Color(255, 100, 200));
    }

    private void drawLeaderboard(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 30));
        g2.setColor(new Color(0, 230, 255));
        g2.drawString("LEADERBOARD (MySQL)", 55, 55);

        drawNeonButton(g2, 620, 22, 245, 42, "FILTER: " + filters[filterIndex], new Color(255, 215, 0));

        g2.setFont(new Font("Monospaced", Font.BOLD, 14));
        g2.setColor(Color.YELLOW);
        g2.drawString(String.format("%-4s %-13s %-24s %-8s %-7s %-6s", "ID", "Player", "Lagu", "Skor", "Acc", "Grade"), 55, 105);

        g2.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g2.setColor(Color.WHITE);
        if (leaderboardView.isEmpty()) {
            g2.drawString("Belum ada data untuk filter ini atau Database MySQL belum aktif.", 160, 260);
        } else {
            int y = 138;
            int shown = 0;
            for (ScoreRecord r : leaderboardView) {
                if (shown++ >= 10) break;
                String shortTitle = r.getSongTitle().length() > 22 ? r.getSongTitle().substring(0, 22) : r.getSongTitle();
                String line = String.format("%-4d %-13s %-24s %-8d %5.1f%%  %-6s",
                        r.getId(), r.getPlayerName(), shortTitle, r.getScore(), r.getAccuracy(), r.getGrade());
                g2.drawString(line, 55, y);
                y += 34;
            }
        }

        drawNeonButton(g2, 55,  540, 185, 46, "EXPORT CSV", new Color(0, 230, 150));
        drawNeonButton(g2, 260, 540, 185, 46, "EDIT NAMA",  new Color(160, 120, 255));
        drawNeonButton(g2, 465, 540, 185, 46, "HAPUS SKOR", new Color(255, 80, 90));
        drawNeonButton(g2, 670, 540, 195, 46, "KEMBALI",    new Color(255, 100, 200));
    }

    private boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        int mx = e.getX(), my = e.getY();
        if (currentState == State.START) {
            if (inRect(mx, my, 310, 285, 300, 54)) {
                currentState = State.SONG_SELECT;
            } else if (inRect(mx, my, 310, 355, 300, 50)) {
                loadLeaderboardData();
                currentState = State.LEADERBOARD;
            } else if (inRect(mx, my, 310, 420, 300, 50)) {
                String input = JOptionPane.showInputDialog(this, "Masukkan Nama Player (2-20 karakter):", playerName);
                if (input != null) {
                    try {
                        playerName = controller.validatePlayerName(input);
                    } catch (InvalidPlayerNameException ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Nama", JOptionPane.WARNING_MESSAGE);
                    }
                }
            } else if (inRect(mx, my, 310, 485, 300, 50)) {
                System.exit(0);
            }
        } else if (currentState == State.SONG_SELECT) {
            if (inRect(mx, my, 725, 25, 140, 42)) {
                currentState = State.START;
            } else if (hoveredSongIndex >= 0) {
                startSong(songs[hoveredSongIndex]);
            }
        } else if (currentState == State.PLAYING) {
            handleHitAttempt(mx, my);
        } else if (currentState == State.RESULT) {
            if (inRect(mx, my, 200, 445, 240, 52)) startSong(selectedSong);
            else if (inRect(mx, my, 480, 445, 240, 52)) currentState = State.SONG_SELECT;
        } else if (currentState == State.LEADERBOARD) {
            if (inRect(mx, my, 620, 22, 245, 42)) {
                filterIndex = (filterIndex + 1) % filters.length;
                leaderboardView = controller.filterAndSortScores(leaderboardRaw, filters[filterIndex]);
            } else if (inRect(mx, my, 55, 540, 185, 46)) {
                try {
                    controller.exportLeaderboardToCSV(leaderboardView, "leaderboard_export.csv");
                    JOptionPane.showMessageDialog(this, "Berhasil ekspor ke leaderboard_export.csv!");
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this, "Gagal ekspor CSV: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            } else if (inRect(mx, my, 260, 540, 185, 46)) {
                String idStr = JOptionPane.showInputDialog(this, "Masukkan ID skor yang ingin diubah namanya:");
                if (idStr != null && !idStr.trim().isEmpty()) {
                    String newName = JOptionPane.showInputDialog(this, "Masukkan nama pemain baru:");
                    try {
                        int id = Integer.parseInt(idStr.trim());
                        String validName = controller.validatePlayerName(newName);
                        controller.updatePlayerName(id, validName);
                        loadLeaderboardData();
                        JOptionPane.showMessageDialog(this, "Nama berhasil diperbarui!");
                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(this, "ID harus berupa angka!", "Input Salah", JOptionPane.WARNING_MESSAGE);
                    } catch (InvalidPlayerNameException | DatabaseOperationException ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
                    }
                }
            } else if (inRect(mx, my, 465, 540, 185, 46)) {
                String idStr = JOptionPane.showInputDialog(this, "Masukkan ID skor yang ingin dihapus:");
                if (idStr != null && !idStr.trim().isEmpty()) {
                    try {
                        int id = Integer.parseInt(idStr.trim());
                        controller.deleteScore(id);
                        loadLeaderboardData();
                        JOptionPane.showMessageDialog(this, "Data skor berhasil dihapus!");
                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(this, "ID harus berupa angka!", "Input Salah", JOptionPane.WARNING_MESSAGE);
                    } catch (DatabaseOperationException ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
                    }
                }
            } else if (inRect(mx, my, 670, 540, 195, 46)) {
                currentState = State.START;
            }
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        if (currentState == State.SONG_SELECT) {
            hoveredSongIndex = -1;
            for (int i = 0; i < songs.length; i++) {
                int bx = 55 + (i / 5) * 420;
                int by = 105 + (i % 5) * 98;
                if (inRect(mouseX, mouseY, bx, by, 390, 82)) {
                    hoveredSongIndex = i;
                    break;
                }
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (currentState == State.PLAYING) {
            if (e.getKeyCode() == KeyEvent.VK_Z || e.getKeyCode() == KeyEvent.VK_X) {
                handleHitAttempt(mouseX, mouseY);
            } else if (e.getKeyCode() == KeyEvent.VK_OPEN_BRACKET || e.getKeyCode() == KeyEvent.VK_MINUS) {
                liveOffsetMs -= 25;
            } else if (e.getKeyCode() == KeyEvent.VK_CLOSE_BRACKET || e.getKeyCode() == KeyEvent.VK_EQUALS) {
                liveOffsetMs += 25;
            } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                AudioManager.getInstance().stopSong();
                currentState = State.SONG_SELECT;
            }
        }
    }

    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
    @Override public void mouseDragged(MouseEvent e) { mouseMoved(e); }
    @Override public void keyTyped(KeyEvent e) {}
    @Override public void keyReleased(KeyEvent e) {}
}