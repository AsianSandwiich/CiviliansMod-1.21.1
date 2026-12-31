package net.asian.civiliansmod.networking.payload.npc.skin;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;

import net.asian.civiliansmod.entity.SkinManager;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;

public record ChangeBaseSkinPayload(UUID npcUuid, int baseVariant) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChangeBaseSkinPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "npc_base_skin_edit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChangeBaseSkinPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ChangeBaseSkinPayload::npcUuid,
            ByteBufCodecs.INT, ChangeBaseSkinPayload::baseVariant,
            ChangeBaseSkinPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;
        if (baseVariant < 0 || baseVariant >= SkinManager.BASE_VARIANT_COUNT) return;
        entity.getSkinManager().setBaseVariant(baseVariant);
        PlayerLookup.tracking(entity).forEach(entity::syncSkinTo);
    }
}
