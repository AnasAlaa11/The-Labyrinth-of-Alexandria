package com.alexu.cse223.labyrinth.domain.events;

import com.alexu.cse223.labyrinth.domain.model.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.Score;

/**
 * The game finished. It is always the last event of the turn in which the game ended.
 *
 * @param gameId the game
 * @param turn   the turn number
 * @param result WON or LOST
 * @param score  final score
 */
public record GameEnded(String gameId, int turn, GameStatus result, Score score) implements DomainEvent {
}
