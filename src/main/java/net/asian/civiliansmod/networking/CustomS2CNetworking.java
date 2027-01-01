package net.asian.civiliansmod.networking;

import net.asian.civiliansmod.networking.payload.npc.NpcSpawnPayload;
import net.asian.civiliansmod.networking.payload.npc.dialogue.*;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeBaseSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ClientNpcSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.SyncSkinPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class CustomS2CNetworking {
    static {
        ClientPlayNetworking.registerGlobalReceiver(OpenScreenDialoguesPayload.TYPE, OpenScreenDialoguesPayload::handlePacket);
        ClientPlayNetworking.registerGlobalReceiver(ClientNpcSkinPayload.TYPE, ClientNpcSkinPayload::handlePacket);
        ClientPlayNetworking.registerGlobalReceiver(SyncSkinPayload.TYPE, SyncSkinPayload::handlePacket);
        ClientPlayNetworking.registerGlobalReceiver(NpcSpawnPayload.TYPE, NpcSpawnPayload::handlePacket);
        ClientPlayNetworking.registerGlobalReceiver(DialogueSyncPayload.TYPE, DialogueSyncPayload::handlePacket);
    }
    public static void intialize() {
    }
}
