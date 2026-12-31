package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;

public record ClientDialogueSyncPayload(UUID npcUuid) implements CustomPacketPayload {
    public static final Type<ClientDialogueSyncPayload> ID = new Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "client_dialogue_sync_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientDialogueSyncPayload>
            CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,
                ClientDialogueSyncPayload::npcUuid,
                ClientDialogueSyncPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;
        try {
            ServerPlayNetworking.send(
                    context.player(),
                    new DialogueSyncPayload(
                            entity.getId(),
                            entity.getChatManager().getDialogues(),
                            entity.getChatManager().getCustomDialogues()
                    ));
        } catch (Exception e) {
            CiviliansMod.LOGGER.error("[CiviliansMod] Failed sending DialogueSyncPayload for NPC {}", this.npcUuid, e);
        }
    }
}
