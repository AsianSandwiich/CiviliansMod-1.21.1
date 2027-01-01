package net.asian.civiliansmod.networking;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.UUID;

public record NPCDataPayload(UUID npcUuid, String name, boolean paused, boolean following, boolean battleBuddy, float wanderRadius) implements FabricPacket {
    public static final PacketType<NPCDataPayload> TYPE = PacketType.create(
            new Identifier("civiliansmod", "npc_data"), NPCDataPayload::read);

    private static NPCDataPayload read(PacketByteBuf buf) {
        return new NPCDataPayload(buf.readUuid(), buf.readString(), buf.readBoolean(),
                buf.readBoolean(), buf.readBoolean(), buf.readFloat());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
        buf.writeString(name);
        buf.writeBoolean(paused);
        buf.writeBoolean(following);
        buf.writeBoolean(battleBuddy);
        buf.writeFloat(wanderRadius);
    }

    @Override
    public PacketType<NPCDataPayload> getType() {
        return TYPE;
    }

    public static void handlePacket(NPCDataPayload payload, ServerPlayerEntity player, PacketSender responseSender) {
        Entity entity = player.getServerWorld().getEntity(payload.npcUuid);
        if (entity instanceof NPCEntity npc && !npc.isDowned()) {
            npc.setCustomName(Text.literal(payload.name));
            npc.setPaused(payload.paused);
            npc.updateFollowPlayer(payload.following, player);
            npc.setBattleBuddy(payload.battleBuddy);
            npc.setWanderRadius(payload.wanderRadius);
        }
    }
}