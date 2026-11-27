package com.entitycontrol.config;

import java.util.*;

/** Regra de uma entidade, serializada em entities.json. */
public final class EntityRule {
    /** false = bloqueia spawn natural. */
    public boolean naturalSpawnEnabled = true;
    /** IDs de itens (ex.: "minecraft:bone") cujo drop está desativado. */
    public List<String> disabledLootEntries = new ArrayList<>();

    /** Cache para consulta O(1) em tempo de jogo (não serializado). */
    private transient volatile Set<String> lookup;

    public EntityRule() {}

    public EntityRule(boolean spawnEnabled, Collection<String> disabled) {
        this.naturalSpawnEnabled = spawnEnabled;
        this.disabledLootEntries = new ArrayList<>(new TreeSet<>(disabled));
    }

    /** Corrige campos nulos vindos de JSON editado à mão. */
    public void sanitize() {
        if (disabledLootEntries == null) disabledLootEntries = new ArrayList<>();
        disabledLootEntries = new ArrayList<>(new TreeSet<>(disabledLootEntries));
        lookup = null;
    }

    public Set<String> disabledSet() {
        Set<String> s = lookup;
        if (s == null) {
            s = Collections.unmodifiableSet(new HashSet<>(disabledLootEntries));
            lookup = s;
        }
        return s;
    }

    public boolean isDefault() {
        return naturalSpawnEnabled && (disabledLootEntries == null || disabledLootEntries.isEmpty());
    }
}
