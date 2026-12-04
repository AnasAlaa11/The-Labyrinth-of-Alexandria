package com.alexu.cse223.labyrinth.domain.port;

import com.alexu.cse223.labyrinth.domain.model.MazeDefinition;
import com.alexu.cse223.labyrinth.domain.model.MazeLoadException;

/**
 * Port (Adapter target): anything that can deliver one maze to the catalogue, whatever the storage or file
 * format behind it. The catalogue only knows this interface, so a new format means a new adapter class and
 * no change to the catalogue, the validator or the engine.
 */
public interface MazeSource {

    /**
     * Name that identifies this source in log and error messages (for example the file it reads).
     *
     * @return a short human-readable name, never {@code null}
     */
    String sourceName();

    /**
     * Reads the maze and converts it to the domain's own {@link MazeDefinition}. The result is raw data: it is
     * validated afterwards by the catalogue, not here.
     *
     * @return the maze definition, never {@code null}
     * @throws MazeLoadException if the data cannot be found, cannot be read or is not in the expected format
     */
    MazeDefinition load();
}
