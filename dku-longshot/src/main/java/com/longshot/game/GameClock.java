package com.longshot.game;

import org.springframework.stereotype.Component;

import java.time.*;

/** Game days use Asia/Shanghai time. Tests can swap the clock. */
@Component
public class GameClock {

    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private volatile Clock clock = Clock.system(ZONE);

    public Instant now() { return clock.instant(); }

    public LocalDate today() { return LocalDate.now(clock); }

    public Duration untilTomorrow() {
        ZonedDateTime now = ZonedDateTime.now(clock);
        return Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(ZONE));
    }

    /** Test hook. */
    public void setClock(Clock c) { this.clock = c.withZone(ZONE); }

    public void reset() { this.clock = Clock.system(ZONE); }
}
