package com.alexu.cse223.labyrinth.domain.port;

/**
 * Port for all randomness in the game. The domain never calls {@code Math.random()}: it draws numbers from
 * this interface, so a seeded implementation replays a game identically and tests can script the numbers.
 */
public interface RandomSource {

    /**
     * Next random number.
     *
     * @return a value in [0.0, 1.0)
     */
    double nextDouble();

    /**
     * Next random integer.
     *
     * @param bound exclusive upper limit, must be positive
     * @return a value in [0, bound)
     * @throws IllegalArgumentException if {@code bound} is not positive
     */
    int nextInt(int bound);
}
