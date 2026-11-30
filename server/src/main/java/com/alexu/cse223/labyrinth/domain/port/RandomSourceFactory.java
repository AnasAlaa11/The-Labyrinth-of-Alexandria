package com.alexu.cse223.labyrinth.domain.port;

/** Port that creates a fresh {@link RandomSource} from a seed, one per game. */
public interface RandomSourceFactory {

    /**
     * Creates a random source.
     *
     * @param seed the seed; two sources created with the same seed give the same sequence
     * @return a new random source
     */
    RandomSource create(long seed);
}
