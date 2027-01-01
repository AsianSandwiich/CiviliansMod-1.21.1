package net.asian.civiliansmod.networking.payload.npc.dialogue;

import com.google.gson.Gson;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public record DialogueSyncPayload(int npcId, String info) implements FabricPacket {
    private static final Gson GSON = new Gson();
    // Base64 is ASCII. Leave room for the entity ID and the string length in a 1 MiB payload.
    private static final int MAX_ENCODED_LENGTH = 1_048_560;
    public static final PacketType<DialogueSyncPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "dialogue_sync"), DialogueSyncPayload::read);

    private record Snapshot(Map<String, Map<NpcChat.ChatReason, List<String>>> dialogues,
                            Map<NpcChat.ChatReason, List<String>> custom) {}

    private static DialogueSyncPayload read(PacketByteBuf buf) {
        return new DialogueSyncPayload(buf.readInt(), buf.readString(MAX_ENCODED_LENGTH));
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(npcId);
        buf.writeString(info, MAX_ENCODED_LENGTH);
    }

    public DialogueSyncPayload(int npcId,
                               Map<String, Map<NpcChat.ChatReason, List<String>>> dialogues,
                               Map<NpcChat.ChatReason, List<String>> customDialogues) throws IOException {
        this(npcId, compress(GSON.toJson(new Snapshot(dialogues, customDialogues))));
    }

    @Override
    public PacketType<DialogueSyncPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ClientPlayerEntity player, PacketSender responseSender) {
        if (!(player.getWorld().getEntityById(npcId) instanceof NPCEntity npc)) return;

        try {
            Snapshot snapshot = GSON.fromJson(decompress(info), Snapshot.class);
            npc.getChatManager().setDialogues(snapshot.dialogues() == null ? Map.of() : snapshot.dialogues());
            npc.getChatManager().setCustomDialogues(snapshot.custom() == null ? Map.of() : snapshot.custom());
            npc.dialoguesReceived = true;
            if (MinecraftClient.getInstance().currentScreen instanceof CustomChatScreen screen && screen.isForNpc(npcId)) {
                screen.fullInit();
            }
        } catch (IOException | RuntimeException e) {
            CiviliansMod.LOGGER.error("[CiviliansMod] Failed to sync dialogues for NPC {}", npcId, e);
        }
    }

    public static String compress(String str) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            gzip.write(str.getBytes(StandardCharsets.UTF_8));
        }
        String encoded = Base64.getEncoder().encodeToString(bytes.toByteArray());
        if (encoded.length() > MAX_ENCODED_LENGTH) throw new IOException("Dialogue snapshot exceeds the packet limit");
        return encoded;
    }

    public static String decompress(String compressed) throws IOException {
        byte[] data = Base64.getDecoder().decode(compressed);
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(data))) {
            return new String(gzip.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
