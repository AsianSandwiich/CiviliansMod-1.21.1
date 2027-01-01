package net.asian.civiliansmod.networking;

import net.asian.civiliansmod.CiviliansMod;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;

import java.util.UUID;

public record PlayerLanguagePayload(UUID playerUUID, String language) implements FabricPacket {
    public static final PacketType<PlayerLanguagePayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "player_language"), PlayerLanguagePayload::read);

    private static PlayerLanguagePayload read(PacketByteBuf buf) {
        return new PlayerLanguagePayload(buf.readUuid(), buf.readString());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(playerUUID);
        buf.writeString(language);
    }

    @Override
    public PacketType<PlayerLanguagePayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        CiviliansMod.playerLanguages.put(player.getUuid(), language);
    }
}
