package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.port.SeedProvider;

import java.time.Clock;
import java.util.Objects;

/**
 * {@link SeedProvider} adapter that derives an omitted game seed from an injected clock.
 *
 * <p>Using the injected clock keeps seed resolution controllable in tests and avoids hidden reads of the
 * process system clock. If the clock has not advanced since the previous request (or moves backwards),
 * the provider increments the last issued value. A shared application-scoped provider therefore never
 * issues the same omitted seed twice, including for concurrent game creation requests.
 */
public final class ClockSeedProvider implements SeedProvider {

    private final Clock clock;
    private long lastSeed;
    private boolean seedIssued;

    /**
     * Creates the provider.
     *
     * @param clock the clock used to resolve omitted seeds
     */
    public ClockSeedProvider(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Returns a unique, monotonically increasing seed derived from the injected clock.
     *
     * <p>The first call returns the clock's millisecond value. Later calls return the newer clock
     * value when it advances, or the previous seed plus one when time is unchanged or moves backwards.
     * The method is synchronized so simultaneous requests cannot receive duplicate values.</p>
     *
     * @return a unique seed for this provider instance
     * @throws ArithmeticException if the seed sequence reaches {@link Long#MAX_VALUE}
     */
    @Override
    public synchronized long nextSeed() {
        long clockSeed = clock.millis();
        if (!seedIssued || clockSeed > lastSeed) {
            lastSeed = clockSeed;
        } else {
            lastSeed = Math.incrementExact(lastSeed);
        }
        seedIssued = true;
        return lastSeed;
    }
}
