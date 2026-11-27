package com.entitycontrol.server;

import com.entitycontrol.EntityControlMod;
import com.google.gson.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.Reader;
import java.util.*;

/**
 * Extrai os itens possíveis de uma loot table lendo o JSON efetivo do servidor
 * (inclui overrides de datapacks). Segue referências "loot_table", tags e
 * entradas compostas (alternatives/group/sequence).
 */
public final class LootTableScanner {
    private static final int MAX_DEPTH = 8;
    private static final int MAX_ITEMS = 512;

    private LootTableScanner() {}

    public static List<String> scan(MinecraftServer server, ResourceLocation tableId) {
        Set<String> out = new TreeSet<>();
        collectTable(server.getResourceManager(), tableId, out, 0, new HashSet<>());
        return new ArrayList<>(out);
    }

    private static void collectTable(ResourceManager rm, ResourceLocation id, Set<String> out, int depth, Set<ResourceLocation> path) {
        if (depth > MAX_DEPTH || !path.add(id)) return; // limite de profundidade + anti-ciclo
        try {
            ResourceLocation file = new ResourceLocation(id.getNamespace(), "loot_tables/" + id.getPath() + ".json");
            Optional<Resource> res = rm.getResource(file);
            if (res.isEmpty()) return;
            try (Reader reader = res.get().openAsReader()) {
                collectTableJson(rm, JsonParser.parseReader(reader), out, depth, path);
            } catch (IOException | RuntimeException e) {
                EntityControlMod.LOGGER.debug("[EntityControl] Falha ao ler loot table {}", id, e);
            }
        } finally {
            path.remove(id);
        }
    }

    private static void collectTableJson(ResourceManager rm, JsonElement root, Set<String> out, int depth, Set<ResourceLocation> path) {
        if (!root.isJsonObject()) return;
        JsonElement pools = root.getAsJsonObject().get("pools");
        if (pools == null || !pools.isJsonArray()) return;
        for (JsonElement pool : pools.getAsJsonArray()) {
            if (!pool.isJsonObject()) continue;
            JsonElement entries = pool.getAsJsonObject().get("entries");
            if (entries != null && entries.isJsonArray()) {
                for (JsonElement entry : entries.getAsJsonArray()) collectEntry(rm, entry, out, depth, path);
            }
        }
    }

    private static void collectEntry(ResourceManager rm, JsonElement element, Set<String> out, int depth, Set<ResourceLocation> path) {
        if (!element.isJsonObject() || out.size() >= MAX_ITEMS) return;
        JsonObject o = element.getAsJsonObject();
        String type = str(o, "type");
        if (type == null) type = "";
        else if (!type.contains(":")) type = "minecraft:" + type;

        switch (type) {
            case "minecraft:item" -> addItem(str(o, "name"), out);
            case "minecraft:tag" -> addTag(str(o, "name"), out);
            case "minecraft:loot_table" -> {
                JsonElement ref = o.has("value") ? o.get("value") : o.get("name");
                if (ref == null) return;
                if (ref.isJsonPrimitive()) {
                    ResourceLocation rl = ResourceLocation.tryParse(ref.getAsString());
                    if (rl != null) collectTable(rm, rl, out, depth + 1, path);
                } else {
                    collectTableJson(rm, ref, out, depth + 1, path); // tabela inline
                }
            }
            case "minecraft:empty", "minecraft:dynamic" -> { }
            default -> {
                // alternatives / group / sequence e tipos customizados de outros mods
                JsonElement children = o.get("children");
                if (children != null && children.isJsonArray()) {
                    for (JsonElement c : children.getAsJsonArray()) collectEntry(rm, c, out, depth, path);
                }
                addItem(str(o, "name"), out); // fallback: só adiciona se for um item válido
            }
        }
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    private static void addItem(String name, Set<String> out) {
        if (name == null || out.size() >= MAX_ITEMS) return;
        ResourceLocation rl = ResourceLocation.tryParse(name);
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return;
        if (ForgeRegistries.ITEMS.getValue(rl) == Items.AIR) return;
        out.add(rl.toString());
    }

    private static void addTag(String name, Set<String> out) {
        ResourceLocation rl = name == null ? null : ResourceLocation.tryParse(name);
        if (rl == null) return;
        TagKey<Item> key = TagKey.create(Registries.ITEM, rl);
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(key)) {
            addItem(BuiltInRegistries.ITEM.getKey(holder.value()).toString(), out);
        }
    }
}
