package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

import java.util.UUID;

public record ClientDialogueSyncPayload(UUID npcUuid) implements FabricPacket {
    public static final PacketType<ClientDialogueSyncPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "client_dialogue_sync_request"), ClientDialogueSyncPayload::read);

    private static ClientDialogueSyncPayload read(PacketByteBuf buf) {
        return new ClientDialogueSyncPayload(buf.readUuid());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
    }

    @Override
    public PacketType<ClientDialogueSyncPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        ServerWorld world = player.getServerWorld();
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;
        entity.getChatManager().syncDialoguesTo(player);
    }
}
