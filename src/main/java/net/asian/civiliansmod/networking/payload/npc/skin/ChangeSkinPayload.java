package net.asian.civiliansmod.networking.payload.npc.skin;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

public record ChangeSkinPayload(UUID npcUuid, boolean slim, byte[] skin) implements FabricPacket {
    public static final PacketType<ChangeSkinPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "npc_skin_edit"), ChangeSkinPayload::read);

    private static final int MAX_SKIN_BYTES = 32767 - 16 - 1 - 3;

    private static ChangeSkinPayload read(PacketByteBuf buf) {
        return new ChangeSkinPayload(buf.readUuid(), buf.readBoolean(), buf.readByteArray(MAX_SKIN_BYTES));
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
        buf.writeBoolean(slim);
        buf.writeByteArray(skin);
    }

    public ChangeSkinPayload(UUID npcUuid, boolean slim, SkinIdentifier skinIdentifier) {
        this(
                npcUuid,
                slim,
                NPCUtil.images.getOrDefault(skinIdentifier, new byte[0])
        );
    }

    @Override
    public PacketType<ChangeSkinPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        ServerWorld world = player.getServerWorld();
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