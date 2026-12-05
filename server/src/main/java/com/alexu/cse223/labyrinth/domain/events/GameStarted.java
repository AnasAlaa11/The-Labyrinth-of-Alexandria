package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.Position;
import java.util.List;

/**
 * Published once when a game begins; gives observers (e.g. the HUD) the initial values.
 *
 * @param gameId     the game
 * @param turn       always 0
 * @param playerName the player
 * @param mazeId     the maze played
 * @param levelId    the difficulty level
 * @param seed       the seed of the game's random source
 * @param hero       the hero's starting cell
 * @param lives      the hero's starting lives
 * @param exits      all exit cells (the compass needs them)
 */
public record GameStarted(String gameId, int turn, String playerName, String mazeId, String levelId,
                          long seed, Position hero, int lives, List<Position> exits) implements DomainEvent {

    /** Copies the exit list so the event stays immutable whatever the caller does with its own list. */
    public GameStarted {
        exits = List.copyOf(exits);
    }
}
