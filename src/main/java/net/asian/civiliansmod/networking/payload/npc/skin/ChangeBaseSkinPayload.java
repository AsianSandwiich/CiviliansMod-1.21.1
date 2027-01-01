package net.asian.civiliansmod.networking.payload.npc.skin;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.asian.civiliansmod.entity.SkinManager;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import java.util.UUID;

public record ChangeBaseSkinPayload(UUID npcUuid, int baseVariant) implements FabricPacket {
    public static final PacketType<ChangeBaseSkinPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "npc_base_skin_edit"), ChangeBaseSkinPayload::read);

    private static ChangeBaseSkinPayload read(PacketByteBuf buf) {
        return new ChangeBaseSkinPayload(buf.readUuid(), buf.readInt());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
        buf.writeInt(baseVariant);
    }

    @Override
    public PacketType<ChangeBaseSkinPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        ServerWorld world = player.getServerWorld();
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;
        if (baseVariant < 0 || baseVariant >= SkinManager.BASE_VARIANT_COUNT) return;
        entity.getSkinManager().setBaseVariant(baseVariant);
        PlayerLookup.tracking(entity).forEach(entity::syncSkinTo);
    }
}
