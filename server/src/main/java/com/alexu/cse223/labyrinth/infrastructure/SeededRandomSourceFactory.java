package com.alexu.cse223.labyrinth.infrastructure;

import com.alexu.cse223.labyrinth.domain.port.RandomSource;
import com.alexu.cse223.labyrinth.domain.port.RandomSourceFactory;

/** Adapter: creates {@link SeededRandomSource} instances. */
public final class SeededRandomSourceFactory implements RandomSourceFactory {

    /** {@inheritDoc} */
    @Override
    public RandomSource create(long seed) {
        return new SeededRandomSource(seed);
    }
}
