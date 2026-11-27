package com.entitycontrol.client;

import com.entitycontrol.network.NetworkHandler;
import com.entitycontrol.network.SaveConfigPacket;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Estado cliente: lista recebida do servidor + envio das alterações. */
public final class ClientData {
    private static List<ClientEntity> entities = List.of();

    private ClientData() {}

    public static List<ClientEntity> all() {
        return entities;
    }

    public static void set(List<ClientEntity> list) {
        entities = list;
    }

    public static int dirtyCount() {
        int n = 0;
        for (ClientEntity e : entities) if (e.isDirty()) n++;
        return n;
    }

    /** Envia (em lotes) apenas as entidades realmente alteradas e confirma o estado local. */
    public static void save(Collection<ClientEntity> targets) {
        List<ClientEntity> dirty = new ArrayList<>();
        for (ClientEntity e : targets) if (e.isDirty()) dirty.add(e);
        if (dirty.isEmpty()) return;

        int batches = (dirty.size() + NetworkHandler.SAVE_BATCH - 1) / NetworkHandler.SAVE_BATCH;
        for (int i = 0; i < batches; i++) {
            int from = i * NetworkHandler.SAVE_BATCH;
            int to = Math.min(dirty.size(), from + NetworkHandler.SAVE_BATCH);
            List<SaveConfigPacket.Change> changes = new ArrayList<>();
            for (ClientEntity e : dirty.subList(from, to)) {
                changes.add(new SaveConfigPacket.Change(e.id, e.spawnEnabled, new ArrayList<>(e.disabled)));
            }
            // O último lote pede ao servidor para gravar o JSON em disco
            NetworkHandler.CHANNEL.sendToServer(new SaveConfigPacket(i == batches - 1, changes));
        }
        for (ClientEntity e : dirty) e.markSaved();
    }
}
