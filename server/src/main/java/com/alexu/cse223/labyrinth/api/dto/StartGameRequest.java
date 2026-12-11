package com.alexu.cse223.labyrinth.api.dto;

/**
 * Body of {@code POST /api/games}.
 *
 * <p>The difficulty is sent as {@code level} (this is what the Angular client sends). For convenience the
 * server also accepts the same value under the name {@code levelId}, which is how the class diagrams name it.
 * If both are present, {@code level} wins.</p>
 *
 * @param playerName display name of the player (required, not blank)
 * @param mazeId     id of a maze from {@code GET /api/mazes} (required)
 * @param level      id of a level from {@code GET /api/levels} (required unless {@code levelId} is sent)
 * @param levelId    alias of {@code level}
 * @param seed       optional seed; if it is omitted the server picks one and returns it
 */
public record StartGameRequest(String playerName, String mazeId, String level, String levelId, Long seed) {

    /**
     * The level id the client asked for, whichever of the two field names it used.
     *
     * @return {@code level} if it is present, otherwise {@code levelId} (may be {@code null})
     */
    public String resolvedLevel() {
        return level != null ? level : levelId;
    }
}
