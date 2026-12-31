package net.asian.civiliansmod.networking;

import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import java.util.UUID;

public record NPCDataPayload(UUID npcUuid, String name, boolean paused, boolean following, boolean battleBuddy, float wanderRadius) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NPCDataPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("civiliansmod", "npc_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NPCDataPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, NPCDataPayload::npcUuid,
            ByteBufCodecs.STRING_UTF8, NPCDataPayload::name,
            ByteBufCodecs.BOOL, NPCDataPayload::paused,
            ByteBufCodecs.BOOL, NPCDataPayload::following,
            ByteBufCodecs.BOOL, NPCDataPayload::battleBuddy,
            ByteBufCodecs.FLOAT, NPCDataPayload::wanderRadius,
            NPCDataPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static void handlePacket(NPCDataPayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        Entity entity = player.level().getEntity(payload.npcUuid);
        if (entity instanceof NPCEntity npc && !npc.isDowned()) {
            npc.setCustomName(Component.literal(payload.name));
            npc.setPaused(payload.paused);
            npc.updateFollowPlayer(payload.following, player);
            npc.setBattleBuddy(payload.battleBuddy);
            npc.setWanderRadius(payload.wanderRadius);
        }
    }
}