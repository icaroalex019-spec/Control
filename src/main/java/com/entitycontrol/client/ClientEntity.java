package com.entitycontrol.client;

import com.entitycontrol.network.EntityPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/** Modelo editável (lado cliente) de uma entidade na GUI. */
public final class ClientEntity {
    public record DropInfo(String id, Item item, Component name) {}

    public final String id;
    public final ResourceLocation key;
    public final EntityType<?> type;
    public final Component displayName;
    public final String searchText;
    public final List<DropInfo> drops;
    public final Set<String> disabled = new HashSet<>();
    public boolean spawnEnabled;

    // Estado confirmado no servidor (para detectar alterações pendentes)
    private boolean baseSpawn;
    private Set<String> baseDisabled;

    private ClientEntity(String id, ResourceLocation key, EntityType<?> type, List<DropInfo> drops) {
        this.id = id;
        this.key = key;
        this.type = type;
        this.displayName = type.getDescription();
        this.drops = drops;
        this.searchText = (displayName.getString() + " " + id).toLowerCase(Locale.ROOT);
    }

    /** Retorna null se o tipo não existir neste cliente (mod ausente). */
    public static ClientEntity fromPayload(EntityPayload p) {
        ResourceLocation key = ResourceLocation.tryParse(p.id());
        if (key == null || !ForgeRegistries.ENTITY_TYPES.containsKey(key)) return null;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(key);
        if (type == null) return null;

        List<DropInfo> drops = new ArrayList<>();
        for (String d : p.drops()) {
            ResourceLocation rl = ResourceLocation.tryParse(d);
            boolean known = rl != null && ForgeRegistries.ITEMS.containsKey(rl);
            Item item = known ? ForgeRegistries.ITEMS.getValue(rl) : Items.BARRIER;
            Component name = known ? new ItemStack(item).getHoverName() : Component.literal(d);
            drops.add(new DropInfo(d, item, name));
        }
        ClientEntity e = new ClientEntity(p.id(), key, type, drops);
        e.spawnEnabled = p.spawnEnabled();
        e.disabled.addAll(p.disabled());
        e.markSaved();
        return e;
    }

    public boolean isModded() {
        return !"minecraft".equals(key.getNamespace());
    }

    public int totalDrops() {
        return drops.size();
    }

    public int activeDrops() {
        int n = 0;
        for (DropInfo d : drops) if (!disabled.contains(d.id())) n++;
        return n;
    }

    public boolean isDirty() {
        return spawnEnabled != baseSpawn || !disabled.equals(baseDisabled);
    }

    public void markSaved() {
        baseSpawn = spawnEnabled;
        baseDisabled = new HashSet<>(disabled);
    }
}
