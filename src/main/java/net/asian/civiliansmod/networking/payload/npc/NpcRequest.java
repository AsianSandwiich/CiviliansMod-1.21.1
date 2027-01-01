package net.asian.civiliansmod.networking.payload.npc;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

public record NpcRequest(UUID npcId) implements FabricPacket {
    public static final PacketType<NpcRequest> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "npc_request"), NpcRequest::read);

    private static NpcRequest read(PacketByteBuf buf) {
        return new NpcRequest(buf.readUuid());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcId);
    }

    @Override
    public PacketType<NpcRequest> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        ServerWorld world = player.getServerWorld();
        if (!(world.getEntity(this.npcId) instanceof NPCEntity entity)) return;

    }
}
