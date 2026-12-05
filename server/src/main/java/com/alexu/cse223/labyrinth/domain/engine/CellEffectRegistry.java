package com.alexu.cse223.labyrinth.domain.engine;

import com.alexu.cse223.labyrinth.domain.model.CellType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Finds the effect for a cell type, so the engine never switches on cell types. A new effect is a new
 * {@link CellEffect} class added to the list given to the constructor (or to {@link #withDefaultsAnd}).
 * Each cell type has at most one effect: two effects for the same type are a configuration error.
 */
public final class CellEffectRegistry {

    private final Map<CellType, CellEffect> effects = new EnumMap<>(CellType.class);

    /**
     * Creates a registry.
     *
     * @param all the effects to register
     * @throws NullPointerException     if the list or one of its elements is {@code null}
     * @throws IllegalArgumentException if two effects claim the same cell type
     */
    public CellEffectRegistry(List<CellEffect> all) {
        for (CellEffect e : Objects.requireNonNull(all, "effects")) {
            CellType type = Objects.requireNonNull(e, "effect").appliesTo();
            if (effects.putIfAbsent(type, e) != null) {
                throw new IllegalArgumentException("more than one effect registered for " + type);
            }
        }
    }

    /**
     * Registry with the three standard effects: well, loophole and exit.
     *
     * @return a new registry
     */
    public static CellEffectRegistry withDefaults() {
        return new CellEffectRegistry(defaultEffects());
    }

    /**
     * Registry with the three standard effects plus extra ones, without touching the engine.
     *
     * @param extra additional effects; they must be for cell types the standard effects do not handle
     * @return a new registry
     * @throws IllegalArgumentException if an extra effect claims a type that already has an effect
     */
    public static CellEffectRegistry withDefaultsAnd(CellEffect... extra) {
        List<CellEffect> all = defaultEffects();
        all.addAll(List.of(extra));
        return new CellEffectRegistry(all);
    }

    private static List<CellEffect> defaultEffects() {
        return new ArrayList<>(List.of(new WellEffect(), new LoopholeEffect(), new ExitEffect()));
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
