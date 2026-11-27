package com.entitycontrol.network;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Dados de uma entidade enviados servidor -> cliente. */
public record EntityPayload(String id, boolean spawnEnabled, List<String> drops, List<String> disabled) {
    private static final int MAX_STRINGS = 2048;

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeBoolean(spawnEnabled);
        writeStrings(buf, drops);
        writeStrings(buf, disabled);
    }

    public static EntityPayload read(FriendlyByteBuf buf) {
        String id = buf.readUtf(256);
        boolean spawn = buf.readBoolean();
        return new EntityPayload(id, spawn, readStrings(buf), readStrings(buf));
    }

    public static void writeStrings(FriendlyByteBuf buf, Collection<String> values) {
        buf.writeVarInt(values.size());
        for (String s : values) buf.writeUtf(s, 256);
    }

    public static List<String> readStrings(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_STRINGS) throw new IllegalArgumentException("Lista grande demais: " + n);
        List<String> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(buf.readUtf(256));
        return list;
    }
}
