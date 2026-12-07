package model;

public class ScoreRecord {
    private int id;
    private String playerName;
    private int songId;
    private String songTitle;
    private String difficulty;
    private int score;
    private int maxCombo;
    private double accuracy;
    private String grade;

    public ScoreRecord(String playerName, int songId, String songTitle, String difficulty, int score, int maxCombo, double accuracy, String grade) {
        this.playerName = playerName;
        this.songId = songId;
        this.songTitle = songTitle;
        this.difficulty = difficulty;
        this.score = score;
        this.maxCombo = maxCombo;
        this.accuracy = accuracy;
        this.grade = grade;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getPlayerName() { return playerName; }
    public int getSongId() { return songId; }
    public String getSongTitle() { return songTitle; }
    public String getDifficulty() { return difficulty; }
    public int getScore() { return score; }
    public int getMaxCombo() { return maxCombo; }
    public double getAccuracy() { return accuracy; }
    public String getGrade() { return grade; }
}