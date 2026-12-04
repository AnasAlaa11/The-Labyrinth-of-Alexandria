package com.alexu.cse223.labyrinth.domain.port;

/**
 * Port for resolving a seed when a game request does not provide one.
 *
 * <p>The resolved value must be stored in the resulting {@code GameSetup} and used unchanged to create that
 * session's {@link RandomSource}. A caller-supplied seed takes precedence and must bypass this port.
 */
public interface SeedProvider {

    /**
     * Resolves the seed for one game whose request omitted a seed.
     *
     * @return the seed to record and use for the new game
     */
    long nextSeed();
}
