package net.asian.civiliansmod.networking.payload.npc.dialogue;

import com.google.common.reflect.TypeToken;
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
import net.asian.civiliansmod.gui.CustomChatScreen;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public record DialogueSyncPayload(int npcId, String info) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DialogueSyncPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "dialogue_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DialogueSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, DialogueSyncPayload::npcId,
            ByteBufCodecs.STRING_UTF8, DialogueSyncPayload::info,
            DialogueSyncPayload::new
    );

    public DialogueSyncPayload(int npcId,
                               Map<String, Map<NpcChat.ChatReason, List<String>>> dialogues,
                               Map<NpcChat.ChatReason, List<String>> customDialogues) throws IOException {
        this(
                npcId,
                compress(new Gson().toJson(Map.of(
                        "dialogues", dialogues,
                        "custom", customDialogues
                )))
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ClientPlayNetworking.Context context) {
        if (!(context.player().level() instanceof Level world)) return;
        if (!(world.getEntity(this.npcId) instanceof NPCEntity entity)) return;

        try {
            String json = decompress(info);
            Gson gson = new Gson();

            Map<String, Object> dialoguespack = gson.fromJson(json, new TypeToken<Map<String, Object>>() {}.getType());

            Map<String, Map<NpcChat.ChatReason, List<String>>> dialogueMap = new HashMap<>();
            Map<NpcChat.ChatReason, List<String>> customMap = new HashMap<>();

            if (dialoguespack.containsKey("dialogues")) {
                dialogueMap = gson.fromJson(gson.toJson(dialoguespack.get("dialogues")),
                        new TypeToken<Map<String, Map<NpcChat.ChatReason, List<String>>>>() {}.getType()
                );
            }

            if (dialoguespack.containsKey("custom")) {
                customMap = gson.fromJson(gson.toJson(dialoguespack.get("custom")),
                        new TypeToken<Map<NpcChat.ChatReason, List<String>>>() {}.getType()
                );
            }

            if (customMap == null) {
                customMap = new HashMap<>(); // safety fallback
            }

            String clientLanguage = Minecraft.getInstance().getLanguageManager().getSelected();
            Map<NpcChat.ChatReason, List<String>> dialoguesForLanguage = dialogueMap.get(clientLanguage);

            //fallback to en_us
            if (dialoguesForLanguage == null) {
                dialoguesForLanguage = dialogueMap.get("en_us");
                CiviliansMod.LOGGER.warn("[CiviliansMod] No dialogues for language {}, falling back to en_us", clientLanguage);
            }
            //fallback if en_us not available (only if error in the gen files)
            if (dialoguesForLanguage == null && !dialogueMap.isEmpty()) {
                dialoguesForLanguage = dialogueMap.values().iterator().next();
                CiviliansMod.LOGGER.warn("[CiviliansMod] No en_us dialogues, using first available language");
            }

            if (dialoguesForLanguage != null) {
                Map<String, Map<NpcChat.ChatReason, List<String>>> correctLanguage = new HashMap<>();
                correctLanguage.put(clientLanguage, dialoguesForLanguage);

                entity.getChatManager().setDialogues(correctLanguage);
                entity.getChatManager().setCustomDialogues(customMap);
                entity.dialoguesReceived = true;
                CiviliansMod.LOGGER.info("[CiviliansMod] Set {} dialogues and {} custom for NPC {}", dialoguesForLanguage.size(), customMap.size(), npcId);
            } else {
                CiviliansMod.LOGGER.error("[CiviliansMod] No dialogues available for NPC {}", npcId);
            }

            Minecraft client = Minecraft.getInstance();
            client.execute(() -> {
                // sync again later
                client.execute(() -> {
                    if (client.gui.screen() instanceof CustomChatScreen screen && screen.isForNpc(npcId)) {
                        CiviliansMod.LOGGER.info("[CiviliansMod] Refreshing CustomChatScreen after dialogue sync for NPC " + npcId);
                        screen.fullInit();
                    }
                });
            });
        } catch (Exception e) {
            CiviliansMod.LOGGER.error("[CiviliansMod] Failed to handle DialogueSyncPayload for NPC {}", npcId, e);
        }
    }

    public static String compress(String str) throws IOException {
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(byteStream)) {
            gzip.write(str.getBytes(StandardCharsets.UTF_8));
        }
        return Base64.getEncoder().encodeToString(byteStream.toByteArray());
    }

    public static String decompress(String compressed) throws IOException {
        try {
        byte[] data = Base64.getDecoder().decode(compressed);
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(data))) {
            return new String(gzip.readAllBytes(), StandardCharsets.UTF_8);
        }
        } catch (Exception e) {
            CiviliansMod.LOGGER.error("Decompression error", e);
            throw e;
        }
    }
}
