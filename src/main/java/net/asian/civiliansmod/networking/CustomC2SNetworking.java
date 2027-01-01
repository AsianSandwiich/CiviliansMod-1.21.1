package net.asian.civiliansmod.networking;

import net.asian.civiliansmod.networking.payload.npc.dialogue.*;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeBaseSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeSkinPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class CustomC2SNetworking {

    static {
        ServerPlayNetworking.registerGlobalReceiver(NPCDataPayload.TYPE, NPCDataPayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(AddDialoguePayload.TYPE, AddDialoguePayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(EditDialoguePayload.TYPE, EditDialoguePayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(RemoveDialoguePayload.TYPE, RemoveDialoguePayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(DeleteSelectedDialoguesPayload.TYPE, DeleteSelectedDialoguesPayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(ChangeSkinPayload.TYPE, ChangeSkinPayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(PlayerLanguagePayload.TYPE, PlayerLanguagePayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(ClientDialogueSyncPayload.TYPE, ClientDialogueSyncPayload::handlePacket);
        ServerPlayNetworking.registerGlobalReceiver(ChangeBaseSkinPayload.TYPE, ChangeBaseSkinPayload::handlePacket);
    }
    public static void intialize() {
    }

}
