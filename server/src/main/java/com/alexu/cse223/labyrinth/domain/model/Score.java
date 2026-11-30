package com.alexu.cse223.labyrinth.domain.model;

import java.time.Duration;

/**
 * Summary of a play-through, shown when the game ends.
 *
 * @param gemsCollected  gems picked up (a gem picked up at full lives still counts)
 * @param turns          number of accepted moves; rejected moves are not counted
 * @param livesRemaining lives left, 0 when the game was lost
 * @param elapsed        time from the start of the game to its end (or to "now" if still running)
 */
public record Score(int gemsCollected, int turns, int livesRemaining, Duration elapsed) {
}
