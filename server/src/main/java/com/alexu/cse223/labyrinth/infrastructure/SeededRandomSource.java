package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import java.util.Random;

/** Adapter: a {@link RandomSource} backed by {@link java.util.Random} with a fixed seed. One instance per game. */
public final class SeededRandomSource implements RandomSource {

    private final Random random;

    /**
     * Creates the source.
     *
     * @param seed the seed that fixes the whole sequence
     */
    public SeededRandomSource(long seed) {
        this.random = new Random(seed);
    }

    /** {@inheritDoc} */
    @Override
    public double nextDouble() {
        return random.nextDouble();
    }

    /** {@inheritDoc} */
    @Override
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }
}
