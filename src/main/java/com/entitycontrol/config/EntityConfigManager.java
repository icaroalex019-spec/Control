package com.entitycontrol.config;

import com.entitycontrol.EntityControlMod;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gerencia config/entitycontrol/entities.json.
 * Leituras (spawn/loot) são lock-free; escrita em disco é sincronizada.
 */
public final class EntityConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Type MAP_TYPE = new TypeToken<TreeMap<String, EntityRule>>() {}.getType();

    /** Só guarda regras que diferem do padrão. */
    private static volatile Map<String, EntityRule> rules = new ConcurrentHashMap<>();

    private EntityConfigManager() {}

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("entitycontrol").resolve("entities.json");
    }

    /** Recarrega do disco, aplicando imediatamente (troca atômica do mapa). */
    public static synchronized void load() {
        Path file = file();
        if (!Files.exists(file)) {
            rules = new ConcurrentHashMap<>();
            save(); // cria arquivo vazio
            return;
        }
        Map<String, EntityRule> loaded = new ConcurrentHashMap<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Map<String, EntityRule> parsed = GSON.fromJson(reader, MAP_TYPE);
            if (parsed != null) {
                parsed.forEach((id, rule) -> {
                    if (id == null || rule == null) return;
                    rule.sanitize();
                    if (!rule.isDefault()) loaded.put(id, rule);
                });
            }
            rules = loaded;
            EntityControlMod.LOGGER.info("[EntityControl] {} regra(s) carregada(s) de {}", loaded.size(), file);
        } catch (IOException | JsonParseException ex) {
            // Mantém a configuração anterior se o arquivo estiver inválido
            EntityControlMod.LOGGER.error("[EntityControl] Falha ao ler {}: mantendo config anterior", file, ex);
        }
    }

    public static synchronized void save() {
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("entities.json.tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(new TreeMap<>(rules), MAP_TYPE, w);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            EntityControlMod.LOGGER.error("[EntityControl] Falha ao salvar {}", file, ex);
        }
    }

    /** Atualiza a regra em memória (efeito imediato). Chame save() para persistir. */
    public static void apply(String entityId, boolean spawnEnabled, Collection<String> disabledLoot) {
        EntityRule rule = new EntityRule(spawnEnabled, disabledLoot);
        if (rule.isDefault()) rules.remove(entityId);
        else rules.put(entityId, rule);
    }

    public static EntityRule getRule(String entityId) {
        return rules.get(entityId);
    }

    public static boolean isNaturalSpawnEnabled(String entityId) {
        EntityRule r = rules.get(entityId);
        return r == null || r.naturalSpawnEnabled;
    }

    public static Set<String> getDisabledLoot(String entityId) {
        EntityRule r = rules.get(entityId);
        return r == null ? Collections.emptySet() : r.disabledSet();
    }

    public static int ruleCount() {
        return rules.size();
    }
}
