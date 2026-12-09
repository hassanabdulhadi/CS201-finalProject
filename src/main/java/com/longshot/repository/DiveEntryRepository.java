package com.longshot.repository;

import com.longshot.game.RunKey;
import com.longshot.model.DiveEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiveEntryRepository extends JpaRepository<DiveEntry, Long> {

    List<DiveEntry> findByPlayerIdAndGameDayAndModeAndRunNoOrderByPromptIndex(Long playerId, LocalDate day, RunKey.Mode mode, int runNo);

    Optional<DiveEntry> findByPlayerIdAndGameDayAndModeAndRunNoAndPromptIndex(Long playerId, LocalDate day, RunKey.Mode mode, int runNo, int index);

    default List<DiveEntry> findRun(Long playerId, RunKey run) {
        return findByPlayerIdAndGameDayAndModeAndRunNoOrderByPromptIndex(playerId, run.day(), run.mode(), run.runNo());
    }

    default Optional<DiveEntry> findSlot(Long playerId, RunKey run, int index) {
        return findByPlayerIdAndGameDayAndModeAndRunNoAndPromptIndex(playerId, run.day(), run.mode(), run.runNo(), index);
    }

    /** Most recent free-play run of a player, or none. */
    Optional<DiveEntry> findFirstByPlayerIdAndModeOrderByRunNoDescPromptIndexAsc(Long playerId, RunKey.Mode mode);

    /** How often each answer was given to a prompt by other players in real (non-practice) runs: rows of (answerId, count). */
    @Query("select d.answerId, count(d) from DiveEntry d where d.promptId = :promptId and d.answerId is not null "
            + "and d.mode <> com.longshot.game.RunKey.Mode.PRACTICE and d.player.id <> :excludePlayer group by d.answerId")
    List<Object[]> answerCounts(@Param("promptId") String promptId, @Param("excludePlayer") Long excludePlayer);

    /** Rows of (playerId, displayName, gameDay, runNo, points) for finished prompts of one mode. */
    @Query("select d.player.id, d.player.displayName, d.gameDay, d.runNo, d.points from DiveEntry d "
            + "where d.mode = :mode and d.finishedAt is not null")
    List<Object[]> scoreRows(@Param("mode") RunKey.Mode mode);

    /** Same as {@link #scoreRows} for a single day. */
    @Query("select d.player.id, d.player.displayName, d.gameDay, d.runNo, d.points from DiveEntry d "
            + "where d.mode = :mode and d.finishedAt is not null and d.gameDay = :day")
    List<Object[]> scoreRowsForDay(@Param("mode") RunKey.Mode mode, @Param("day") LocalDate day);

    List<DiveEntry> findByPlayerIdAndAnswerIdIsNotNullOrderByFinishedAtDesc(Long playerId);

    @Modifying
    @Query("delete from DiveEntry d where d.player.id = :playerId and d.gameDay = :day and d.mode = com.longshot.game.RunKey.Mode.PRACTICE")
    int deletePractice(@Param("playerId") Long playerId, @Param("day") LocalDate day);
}
