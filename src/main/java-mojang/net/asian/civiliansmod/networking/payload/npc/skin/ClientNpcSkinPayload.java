package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import com.mojang.blaze3d.platform.NativeImage;

public record ClientNpcSkinPayload(int npcId, boolean slim, byte[] skin) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientNpcSkinPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "client_npc_skin_update"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientNpcSkinPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ClientNpcSkinPayload::npcId,
            ByteBufCodecs.BOOL, ClientNpcSkinPayload::slim,
            ByteBufCodecs.BYTE_ARRAY, ClientNpcSkinPayload::skin,
            ClientNpcSkinPayload::new
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void handlePacket(ClientPlayNetworking.Context context) {
        var clientWorld = context.player().level();
        Entity entityById = clientWorld.getEntity(this.npcId);

        try (NativeImage image = NativeImage.read(skin)) {
            if (image.getHeight() != 64 || image.getWidth() != 64) {
                return;
            }
            String textureName = "synced_npc_skin_" + npcId;
            var provider = new ExternalTextureProvider(TextureResources.from2dImage(() -> textureName, image));
            Identifier skinIdentifier = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, textureName);
            var textures = Minecraft.getInstance().getTextureManager();
            if (!NPCUtil.syncedSkinTextures.add(skinIdentifier)) {
                textures.release(skinIdentifier);
            }
            textures.registerProvider(skinIdentifier, provider);

            SkinIdentifier skin1 = new SkinIdentifier(skinIdentifier, slim, true);

            if (entityById == null) {
                NPCUtil.waitingSync.put(npcId, skin1);
                return;
            }

            if (entityById instanceof NPCEntity npcEntity) {
                npcEntity.getSkinManager().setIdSkin(skin1);
            }
        } catch (Exception e) {
            CiviliansMod.LOGGER.error("Could not load the synchronized skin for civilian {}", npcId, e);
        }
    }
}
