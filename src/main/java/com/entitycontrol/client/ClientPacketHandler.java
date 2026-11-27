package com.entitycontrol.client;

import com.entitycontrol.client.screen.EntityListScreen;
import com.entitycontrol.network.EntityPayload;
import com.entitycontrol.network.SyncDataPacket;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Executa no cliente os pacotes vindos do servidor (isolado para não carregar classes client no server). */
public final class ClientPacketHandler {
    private static List<ClientEntity> buffer = new ArrayList<>();

    private ClientPacketHandler() {}

    public static void onSync(SyncDataPacket pkt) {
        if (pkt.first()) buffer = new ArrayList<>();
        for (EntityPayload p : pkt.entities()) {
            ClientEntity e = ClientEntity.fromPayload(p);
            if (e != null) buffer.add(e);
        }
        if (pkt.last()) {
            ClientData.set(buffer);
            buffer = new ArrayList<>();
            if (pkt.openScreen()) Minecraft.getInstance().setScreen(new EntityListScreen());
        }
    }
}
