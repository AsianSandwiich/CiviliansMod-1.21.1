package net.asian.civiliansmod.networking.payload.npc;

import com.google.gson.Gson;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

public record NpcSpawnPayload(int npcId, String dialogues, byte[] skin) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<NpcSpawnPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "spawn_payload"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NpcSpawnPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, NpcSpawnPayload::npcId,
            ByteBufCodecs.STRING_UTF8, NpcSpawnPayload::dialogues,
            ByteBufCodecs.BYTE_ARRAY, NpcSpawnPayload::skin,
            NpcSpawnPayload::new
    );

    public NpcSpawnPayload(int npcUuid, Map<String, Map<NpcChat.ChatReason, List<String>>> info, Identifier texture) {
        this(
                npcUuid,
                new Gson().toJson(info),
                getBytesFromIdentifier(texture)
        );
    }

    public static byte[] getBytesFromIdentifier(Identifier identifier) {
        try (InputStream input = Minecraft.getInstance()
                .getResourceManager()
                .getResource(identifier)
                .orElseThrow(() -> new IOException("Resource not found: " + identifier))
                .open()) {

            return input.readAllBytes(); // Java 9+

        } catch (IOException e) {
            e.printStackTrace();
            return new byte[0];
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ClientPlayNetworking.Context context) {
        Level world = context.player().level();
        if (!(world.getEntity(this.npcId) instanceof NPCEntity entity)) return;
        if (skin.length != 16384) return;
        entity.getSkinManager().setSkinByteArray(skin);
    }
}
