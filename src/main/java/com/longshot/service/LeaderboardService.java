package com.longshot.service;

import com.longshot.game.GameClock;
import com.longshot.game.RunKey;
import com.longshot.game.Tier;
import com.longshot.repository.DiveEntryRepository;
import com.longshot.structures.TopK;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Leaderboards: today / all-time / best day from daily runs, plus the best single free-play run.
 * Practice runs never count.
 * <ul>
 *   <li>Scores are summed per player in a {@link HashMap} (O(1) per row).</li>
 *   <li>The top 10 come from {@link TopK} (a {@link PriorityQueue} min-heap, O(n log 10)).</li>
 *   <li>The viewer's own rank comes from a {@link TreeSet} ordered by score (desc) then name:
 *       {@code headSet(row).size()} counts everyone ranked above them.</li>
 * </ul>
 */
@Service
public class LeaderboardService {

    public enum Board {
        TODAY("Today"), ALL_TIME("All-time"), BEST_RUN("Best single day"), FREE_BEST("Best free-play run"), LONG_SHOTS("Long Shots found");

        private final String label;
        Board(String label) { this.label = label; }
        public String label() { return label; }
    }

    public record Row(long playerId, String name, int score) { }

    public record Result(List<Row> top, Row me, int myRank, int players) { }

    /** Higher score first; ties broken by name, then id, so the order is total (required by TreeSet). */
    static final Comparator<Row> RANKING = Comparator.comparingInt(Row::score).reversed()
            .thenComparing(Row::name, String.CASE_INSENSITIVE_ORDER).thenComparingLong(Row::playerId);

    private final DiveEntryRepository dives;
    private final GameClock clock;

    public LeaderboardService(DiveEntryRepository dives, GameClock clock) {
        this.dives = dives;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Result board(Board board, long viewerId, int k) {
        List<Row> rows = aggregate(board);
        TopK<Row> top = new TopK<>(k, RANKING.reversed()); // "better" = earlier in RANKING
        TreeSet<Row> ranked = new TreeSet<>(RANKING);
        Row me = null;
        for (Row r : rows) {
            top.offer(r);
            ranked.add(r);
            if (r.playerId() == viewerId) me = r;
        }
        int rank = me == null ? -1 : ranked.headSet(me).size() + 1;
        return new Result(top.result(), me, rank, rows.size());
    }

    List<Row> aggregate(Board board) {
        LocalDate today = clock.today();
        List<Object[]> raw = switch (board) {
            case TODAY -> dives.scoreRowsForDay(RunKey.Mode.DAILY, today);
            case FREE_BEST -> dives.scoreRows(RunKey.Mode.FREE);
            default -> dives.scoreRows(RunKey.Mode.DAILY);
        };
        HashMap<Long, String> names = new HashMap<>();
        HashMap<Long, Integer> score = new HashMap<>();
        HashMap<String, Integer> perRun = new HashMap<>(); // "player|day|run" -> points, for BEST_RUN / FREE_BEST
        for (Object[] r : raw) {
            long id = ((Number) r[0]).longValue();
            String name = (String) r[1];
            LocalDate day = (LocalDate) r[2];
            int runNo = ((Number) r[3]).intValue();
            int pts = ((Number) r[4]).intValue();
            names.put(id, name);
            switch (board) {
                case TODAY, ALL_TIME -> score.merge(id, pts, Integer::sum);
                case LONG_SHOTS -> score.merge(id, pts == Tier.LONG_SHOT.points() ? 1 : 0, Integer::sum);
                case BEST_RUN, FREE_BEST -> perRun.merge(id + "|" + day + "|" + runNo, pts, Integer::sum);
            }
        }
        if (board == Board.BEST_RUN || board == Board.FREE_BEST) {
            for (Map.Entry<String, Integer> e : perRun.entrySet()) {
                long id = Long.parseLong(e.getKey().substring(0, e.getKey().indexOf('|')));
                score.merge(id, e.getValue(), Math::max);
            }
        }
        List<Row> out = new ArrayList<>(score.size());
        score.forEach((id, s) -> out.add(new Row(id, names.get(id), s)));
        return out;
    }
}
