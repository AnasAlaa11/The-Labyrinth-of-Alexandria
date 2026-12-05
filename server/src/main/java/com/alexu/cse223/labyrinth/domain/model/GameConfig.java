package com.alexu.cse223.labyrinth.domain.model;

/**
 * Tuning parameters of the gem rule.
 *
 * @param gemProbability chance (0.0 to 1.0) that a gem appears at the end of a turn
 * @param maxGems        maximum number of gems on the board at the same time (0 disables gems)
 */
public record GameConfig(double gemProbability, int maxGems) {

    /** Values suggested by the specification: p = 0.15 and G = 3. */
    public static final GameConfig DEFAULT = new GameConfig(0.15, 3);

    /**
     * Validates the parameters.
     *
     * @throws IllegalArgumentException if the probability is outside [0, 1] or {@code maxGems} is negative
     */
    public GameConfig {
        if (!Double.isFinite(gemProbability) || gemProbability < 0.0 || gemProbability > 1.0) {
            throw new IllegalArgumentException("gemProbability must be in [0,1]: " + gemProbability);
        }
        if (maxGems < 0) {
            throw new IllegalArgumentException("maxGems must be >= 0: " + maxGems);
        }
    }
}
