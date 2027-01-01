package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;


public record ClientNpcSkinPayload(int npcId, boolean slim, byte[] skin) implements FabricPacket {
    public static final PacketType<ClientNpcSkinPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "client_npc_skin_update"), ClientNpcSkinPayload::read);

    private static ClientNpcSkinPayload read(PacketByteBuf buf) {
        return new ClientNpcSkinPayload(buf.readInt(), buf.readBoolean(), buf.readByteArray(256 * 1024));
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(npcId);
        buf.writeBoolean(slim);
        buf.writeByteArray(skin);
    }

    @Override
    public PacketType<ClientNpcSkinPayload> getType() {
        return TYPE;
    }

    @Environment(EnvType.CLIENT)
    public void handlePacket(ClientPlayerEntity player, PacketSender responseSender) {
        ClientWorld clientWorld = (ClientWorld) player.getWorld();
        Entity entityById = clientWorld.getEntityById(this.npcId);

        try {
            NativeImage image = NativeImage.read(skin);
            if (image.getHeight() != 64 || image.getWidth() != 64) {
                image.close();
                return;
            }
            String textureName = "synced_npc_skin_" + npcId;
            NativeImageBackedTexture dynamicTexture = new NativeImageBackedTexture(image);
            Identifier skinIdentifier = new Identifier(CiviliansMod.MOD_ID, textureName);
            var textures = MinecraftClient.getInstance().getTextureManager();
            if (!NPCUtil.syncedSkinTextures.add(skinIdentifier)) textures.destroyTexture(skinIdentifier);
            textures.registerTexture(skinIdentifier, dynamicTexture);
            SkinIdentifier skin1 = new SkinIdentifier(skinIdentifier, slim, true);

            if (entityById == null) {
                NPCUtil.waitingSync.put(npcId, skin1);
                return;
            }

            if (entityById instanceof NPCEntity npcEntity) {
                npcEntity.getSkinManager().setIdSkin(skin1);
            }
        } catch (Exception e) {
            CiviliansMod.LOGGER.error("error while converting skin files");
            e.printStackTrace();
        }
    }
}
