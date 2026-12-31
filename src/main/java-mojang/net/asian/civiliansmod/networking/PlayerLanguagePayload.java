package net.asian.civiliansmod.networking;

import net.asian.civiliansmod.CiviliansMod;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import java.util.UUID;

public record PlayerLanguagePayload(UUID playerUUID, String language) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerLanguagePayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "player_language"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerLanguagePayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PlayerLanguagePayload::playerUUID,
            ByteBufCodecs.STRING_UTF8, PlayerLanguagePayload::language,
            PlayerLanguagePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        CiviliansMod.playerLanguages.put(playerUUID, language);
    }
}
