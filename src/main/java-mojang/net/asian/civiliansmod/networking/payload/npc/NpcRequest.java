package net.asian.civiliansmod.networking.payload.npc;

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

public record NpcRequest(UUID npcId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NpcRequest> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "npc_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NpcRequest> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, NpcRequest::npcId,
            NpcRequest::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(this.npcId) instanceof NPCEntity entity)) return;

    }
}
