package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

public record ChangeSkinPayload(UUID npcUuid, boolean slim, byte[] skin) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChangeSkinPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "npc_skin_edit"));

    private static final int MAX_SKIN_BYTES = 256 * 1024;

    public static final StreamCodec<RegistryFriendlyByteBuf, ChangeSkinPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ChangeSkinPayload::npcUuid,
            ByteBufCodecs.BOOL, ChangeSkinPayload::slim,
            ByteBufCodecs.BYTE_ARRAY, ChangeSkinPayload::skin,
            ChangeSkinPayload::new
    );

    public ChangeSkinPayload(UUID npcUuid, boolean slim, SkinIdentifier skinIdentifier) {
        this(
                npcUuid,
                slim,
                NPCUtil.images.getOrDefault(skinIdentifier, new byte[0])
        );
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;
        if (!isValidSkin(skin)) return;

        entity.getSkinManager().setSkinByteArray(skin);
        entity.getSkinManager().setSlim(slim);
        PlayerLookup.tracking(entity).forEach(entity::syncSkinTo);
    }

    private static boolean isValidSkin(byte[] skin) {
        if (skin.length == 0 || skin.length > MAX_SKIN_BYTES) return false;
        var reader = ImageIO.getImageReadersByFormatName("PNG").next();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(skin))) {
            reader.setInput(input, true, true);
            return reader.getWidth(0) == 64 && reader.getHeight(0) == 64 && reader.read(0) != null;
        } catch (IOException | RuntimeException e) {
            return false;
        } finally {
            reader.dispose();
        }
    }
}