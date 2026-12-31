package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public record SyncSkinPayload(int npcId, int id) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncSkinPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "sync_skin_payload"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSkinPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SyncSkinPayload::npcId,
            ByteBufCodecs.INT, SyncSkinPayload::id,
            SyncSkinPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ClientPlayNetworking.Context context) {
        var clientWorld = context.player().level();
        Entity entityById = clientWorld.getEntity(this.npcId);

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
