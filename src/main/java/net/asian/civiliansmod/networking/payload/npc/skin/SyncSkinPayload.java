package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;

public record SyncSkinPayload(int npcId, int id) implements FabricPacket {
    public static final PacketType<SyncSkinPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "sync_skin_payload"), SyncSkinPayload::read);

    private static SyncSkinPayload read(PacketByteBuf buf) {
        return new SyncSkinPayload(buf.readInt(), buf.readInt());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(npcId);
        buf.writeInt(id);
    }

    @Override
    public PacketType<SyncSkinPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ClientPlayerEntity player, PacketSender responseSender) {
        ClientWorld clientWorld = (ClientWorld) player.getWorld();
        Entity entityById = clientWorld.getEntityById(this.npcId);

        if (entityById == null) {
            NPCUtil.waitingSync.put(npcId, NPCUtil.getNPCTexture(id));
            return;
        }
        if(entityById instanceof NPCEntity npcEntity) {
            npcEntity.getSkinManager().setBaseVariant(id);
            npcEntity.getSkinManager().setIdSkin(NPCUtil.getNPCTexture(id));
        }
    }
}
