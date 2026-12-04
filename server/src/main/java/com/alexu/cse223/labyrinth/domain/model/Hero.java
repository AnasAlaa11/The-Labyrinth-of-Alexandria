package com.alexu.cse223.labyrinth.domain.model;

import java.util.Objects;

/**
 * The player's explorer: position, lives (0 to 5) and gems collected. It decides nothing itself; the
 * engine moves it and applies the rules.
 */
public final class Hero {

    /** Lives at the start of a game. */
    public static final int INITIAL_LIVES = 3;
    /** Upper limit of lives; gems never push the hero above it. */
    public static final int MAX_LIVES = 5;

    private Position position;
    private int lives = INITIAL_LIVES;
    private int gemsCollected;

    /**
     * Creates a hero with 3 lives and no gems.
     *
     * @param start the starting cell (the maze entrance), not {@code null}
     */
    public Hero(Position start) {
        this.position = Objects.requireNonNull(start, "start");
    }

    /**
     * Current cell.
     *
     * @return the hero's position
     */
    public Position position() {
        return position;
    }

    /**
     * Lives left.
     *
     * @return a value between 0 and {@link #MAX_LIVES}
     */
    public int lives() {
        return lives;
    }

    /**
     * Gems picked up so far, including those picked up while already at the life cap.
     *
     * @return the gem count
     */
    public int gemsCollected() {
        return gemsCollected;
    }

    /**
     * Walks the hero to a cell. No rule is checked here; the engine has done that already.
     *
     * @param p the new position, not {@code null}
     */
    public void moveTo(Position p) {
        this.position = Objects.requireNonNull(p, "p");
    }

    /**
     * Puts the hero back on a cell after a life was lost. Same effect as {@link #moveTo}; a separate
     * name so the engine code reads like the rules.
     *
     * @param p the respawn cell (the entrance), not {@code null}
     */
    public void returnTo(Position p) {
        this.position = Objects.requireNonNull(p, "p");
    }

    /**
     * Removes one life.
     *
     * @return the lives left after the loss; never below 0
     */
    public int loseLife() {
        if (lives > 0) {
            lives--;
        }
        return lives;
    }

    /**
     * Registers a gem pick-up. The gem counter always goes up; lives go up by one only while below the cap.
     *
     * @return {@code true} if a life was gained, {@code false} if the hero already had {@link #MAX_LIVES}
     */
    public boolean collectGem() {
        gemsCollected++;
        if (lives < MAX_LIVES) {
            lives++;
            return true;
        }
        return false;
    }

    /**
     * Whether the hero still has at least one life.
     *
     * @return {@code true} if lives &gt; 0
     */
    public boolean isAlive() {
        return lives > 0;
    }
}
