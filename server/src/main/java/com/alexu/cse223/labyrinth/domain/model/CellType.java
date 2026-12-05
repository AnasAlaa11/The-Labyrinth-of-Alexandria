package com.alexu.cse223.labyrinth.domain.model;

/** The six kinds of maze cell. Every cell of a maze has exactly one of these types. */
public enum CellType {
    /** Solid rock: nobody can enter. */
    WALL(false, false),
    /** Ordinary passage with no effect. The only cell type where gems appear. */
    FLOOR(true, true),
    /** The single start cell; the hero also respawns here after losing a life. */
    ENTRANCE(true, true),
    /** Stepping here wins the game. */
    EXIT(true, true),
    /** Bottomless shaft: costs the hero a life. */
    WELL(true, false),
    /** Collapsed passage: teleports the hero to its paired loophole. */
    LOOPHOLE(true, false);

    private final boolean heroWalkable;
    private final boolean enemyPassable;

    CellType(boolean heroWalkable, boolean enemyPassable) {
        this.heroWalkable = heroWalkable;
        this.enemyPassable = enemyPassable;
    }

    /**
     * Whether the hero may step onto a cell of this type.
     *
     * @return {@code false} only for {@link #WALL}
     */
    public boolean isHeroWalkable() {
        return heroWalkable;
    }

    /**
     * Whether an enemy may step onto a cell of this type. Enemies may enter FLOOR, ENTRANCE, and EXIT,
     * but not WALL, WELL, or LOOPHOLE.
     *
     * @return {@code true} for {@link #FLOOR}, {@link #ENTRANCE}, and {@link #EXIT}
     */
    public boolean isEnemyPassable() {
        return enemyPassable;
    }
}
