package com.longshot.model;

import com.longshot.game.RunKey;
import com.longshot.game.Tier;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

/**
 * One prompt of one player's daily (or practice) run. Created when the prompt is shown, so the 25-second timer is
 * measured on the server from {@code startedAt} and survives page reloads. The unique constraint makes each prompt
 * of a run playable once.
 */
@Entity
@Table(name = "run_entry",
        uniqueConstraints = @UniqueConstraint(name = "ux_run_slot", columnNames = {"player_id", "game_day", "mode", "run_no", "prompt_index"}),
        indexes = {@Index(name = "ix_run_prompt_answer", columnList = "prompt_id, answer_id"),
                @Index(name = "ix_run_day_mode", columnList = "game_day, mode")})
public class DiveEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id")
    private Player player;

    @Column(name = "game_day", nullable = false)
    private LocalDate gameDay;

    @Column(name = "prompt_index", nullable = false)
    private int promptIndex;

    @Column(name = "prompt_id", nullable = false, length = 40)
    private String promptId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RunKey.Mode mode;

    @Column(name = "run_no", nullable = false)
    private int runNo;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant finishedAt;

    @Column(name = "answer_id", length = 80)
    private String answerId;

    @Column(length = 200)
    private String answerName;

    @Column(length = 120)
    private String typedText;

    private int points;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Tier tier;

    private int wrongGuesses;

    private boolean timedOut;

    @Column(length = 600)
    private String explanation;

    protected DiveEntry() { }

    public DiveEntry(Player player, RunKey run, int promptIndex, String promptId, Instant startedAt) {
        this.player = player;
        this.gameDay = run.day();
        this.mode = run.mode();
        this.runNo = run.runNo();
        this.promptIndex = promptIndex;
        this.promptId = promptId;
        this.startedAt = startedAt;
    }

    public boolean isFinished() { return finishedAt != null; }

    public void accept(String answerId, String answerName, String typed, Tier tier, String explanation, Instant at) {
        this.answerId = answerId;
        this.answerName = answerName;
        this.typedText = typed;
        this.tier = tier;
        this.points = tier.points();
        this.explanation = explanation;
        this.finishedAt = at;
    }

    public void timeOut(Instant at) {
        this.timedOut = true;
        this.tier = Tier.MISS;
        this.points = 0;
        this.finishedAt = at;
    }

    public void addWrongGuess() { wrongGuesses++; }

    public Long getId() { return id; }
    public Player getPlayer() { return player; }
    public LocalDate getGameDay() { return gameDay; }
    public int getPromptIndex() { return promptIndex; }
    public String getPromptId() { return promptId; }
    public RunKey.Mode getMode() { return mode; }
    public int getRunNo() { return runNo; }
    public RunKey runKey() { return new RunKey(mode, gameDay, runNo); }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public String getAnswerId() { return answerId; }
    public String getAnswerName() { return answerName; }
    public String getTypedText() { return typedText; }
    public int getPoints() { return points; }
    public Tier getTier() { return tier; }
    public int getWrongGuesses() { return wrongGuesses; }
    public boolean isTimedOut() { return timedOut; }
    public String getExplanation() { return explanation; }
}
