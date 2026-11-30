package com.alexu.cse223.labyrinth.domain.engine;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.alexu.cse223.labyrinth.domain.model.CellType;

/**
 * Finds the effect for a cell type, so the engine never switches on cell types. A new effect is a new
 * {@link CellEffect} class added to the list given to the constructor.
 */
public final class CellEffectRegistry {

    private final Map<CellType, CellEffect> effects = new EnumMap<>(CellType.class);

    /**
     * Creates a registry.
     *
     * @param all the effects to register; if two effects claim the same cell type the later one wins
     */
    public CellEffectRegistry(List<CellEffect> all) {
        for (CellEffect e : all) {
            effects.put(e.appliesTo(), e);
        }
    }

    /**
     * Registry with the three standard effects: well, loophole and exit.
     *
     * @return a new registry
     */
    public static CellEffectRegistry withDefaults() {
        return new CellEffectRegistry(List.of(new WellEffect(), new LoopholeEffect(), new ExitEffect()));
    }

    /**
     * Looks up the effect of a cell type.
     *
     * @param type the cell type the hero stepped on
     * @return the effect, or empty for types without one (FLOOR, ENTRANCE, WALL)
     */
    public Optional<CellEffect> effectFor(CellType type) {
        return Optional.ofNullable(effects.get(type));
    }
}
