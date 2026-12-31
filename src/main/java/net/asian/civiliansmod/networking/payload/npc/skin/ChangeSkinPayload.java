package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.util.Uuids;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

public record ChangeSkinPayload(UUID npcUuid, boolean slim, byte[] skin) implements CustomPayload {
    public static final CustomPayload.Id<ChangeSkinPayload> ID = new CustomPayload.Id<>(Identifier.of(CiviliansMod.MOD_ID, "npc_skin_edit"));

    private static final int MAX_SKIN_BYTES = 256 * 1024;

    public static final PacketCodec<RegistryByteBuf, ChangeSkinPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, ChangeSkinPayload::npcUuid,
            PacketCodecs.BOOLEAN, ChangeSkinPayload::slim,
            PacketCodecs.BYTE_ARRAY, ChangeSkinPayload::skin,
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
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().getWorld() instanceof ServerWorld world)) return;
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