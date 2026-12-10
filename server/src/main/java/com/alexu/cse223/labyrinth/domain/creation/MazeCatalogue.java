package com.alexu.cse223.labyrinth.domain.creation;

import com.alexu.cse223.labyrinth.domain.model.Maze;
import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;
import com.alexu.cse223.labyrinth.domain.port.MazeSource;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The collection of mazes a player can choose from. It asks every {@link MazeSource} for its maze, validates
 * it with the {@link MazeValidator}, turns it into an immutable {@link Maze} and stores it under its id.
 * Loading happens once, when the catalogue is created, and fails fast: if any source is missing, malformed,
 * invalid or has a duplicate id, no catalogue is created and the error says which source is to blame. The
 * catalogue knows nothing about file formats; those live in the adapters behind {@code MazeSource}.
 */
public final class MazeCatalogue {

    private final List<MazeSource> sources;
    private final MazeValidator validator;
    private volatile Map<String, Maze> mazes = Map.of();

    /**
     * Creates the catalogue and loads every maze immediately.
     *
     * @param sources   the maze sources, in the order the mazes should be listed
     * @param validator the validator every maze must pass before it is accepted
     * @throws MazeLoadException if a source fails to load, a maze is invalid or two mazes share an id
     */
    public MazeCatalogue(List<MazeSource> sources, MazeValidator validator) {
        this.sources = List.copyOf(sources);
        this.validator = validator;
        loadAll();
    }

    /**
     * (Re)loads all mazes from the sources. The new set replaces the old one only if every maze loads, so a
     * failed reload leaves the previous catalogue untouched.
     *
     * @throws MazeLoadException if a source fails to load, a maze is invalid or two mazes share an id
     */
    public void loadAll() {
        Map<String, Maze> loaded = new LinkedHashMap<>();
        for (MazeSource source : sources) {
            Maze maze = loadOne(source);
            if (loaded.putIfAbsent(maze.id(), maze) != null) {
                throw new MazeLoadException("maze source '" + source.sourceName()
                        + "': duplicate maze id '" + maze.id() + "'");
            }
        }
        this.mazes = Collections.unmodifiableMap(loaded);
    }

    private Maze loadOne(MazeSource source) {
        try {
            MazeDefinition def = source.load();
            if (def == null) {
                throw new MazeLoadException("the maze source returned no definition");
            }
            if (def.id() == null || def.id().isBlank()) {
                throw new MazeLoadException("the maze has no id");
            }
            validator.validate(def);
            return Maze.of(def);
        } catch (RuntimeException e) {
            throw new MazeLoadException("maze source '" + source.sourceName() + "': " + e.getMessage(), e);
        }
    }

    /**
     * Looks a maze up by its id.
     *
     * @param id the maze id
     * @return the maze, or empty if no maze has that id
     */
    public Optional<Maze> find(String id) {
        return Optional.ofNullable(id == null ? null : mazes.get(id));
    }

    /**
     * All available mazes, in the order of the sources.
     *
     * @return an unmodifiable snapshot list, empty if there are no sources
     */
    public List<Maze> all() {
        return List.copyOf(mazes.values());
    }
}
