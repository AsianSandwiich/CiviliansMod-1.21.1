package net.asian.civiliansmod.entity;

import com.mojang.serialization.Codec;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.DefaultChat;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DialogueSyncPayload;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.NotNull;
import java.io.IOException;
import java.util.*;
import java.util.function.BiConsumer;

public class ChatManager {

    private final NPCEntity npc;
    private final Map<String, Map<NpcChat.ChatReason, List<String>>> dialogues;
    private final Map<NpcChat.ChatReason, List<String>> customDialogues = new EnumMap<>(NpcChat.ChatReason.class);

    public ChatManager(NPCEntity npc) {
        this.npc = npc;
        this.dialogues = new HashMap<>(DefaultChat.getDefaultChat());
    }

    public String getRandomChat(String language, NpcChat.ChatReason reason) {
        List<String> custom = customDialogues.get(reason);
        if (custom != null && !custom.isEmpty()) {
            return custom.get(Random.create().nextInt(custom.size()));
        }

        Map<NpcChat.ChatReason, List<String>> langDialogues = dialogues.get(language);
        if (langDialogues == null || langDialogues.isEmpty()) {
            CiviliansMod.LOGGER.warn("[CiviliansMod] No dialogues for language {}, falling back to en_us (NPC ID: {})", language, npc.getId());
            langDialogues = dialogues.get("en_us");
        }

        if (langDialogues == null && !dialogues.isEmpty()) {
            langDialogues = dialogues.values().iterator().next();
            CiviliansMod.LOGGER.warn("[CiviliansMod] No en_us dialogues, using first available language for NPC {}", npc.getId());
        }

        if (langDialogues == null) {
            CiviliansMod.LOGGER.warn("[CiviliansMod] No dialogues available at all, using placeholder for NPC {}", npc.getId());
            langDialogues = new EnumMap<>(NpcChat.ChatReason.class);
        }

        if (dialogues.isEmpty()) {
            CiviliansMod.LOGGER.error("[CiviliansMod] Dialogue map empty, loading default dialogues for NPC {}", npc.getId());
            dialogues.putAll(DefaultChat.getDefaultChat());
        }

        List<String> messages = langDialogues.getOrDefault(reason, Collections.singletonList("..."));
        if (messages.isEmpty()) messages = Collections.singletonList("...");
        return messages.get(Random.create().nextInt(messages.size()));
    }

    public Map<NpcChat.ChatReason, List<String>> getDialoguesForLanguage(String language) {
        Map<NpcChat.ChatReason, List<String>> existing = dialogues.get(language);
        if (existing != null) return existing;

        Map<NpcChat.ChatReason, List<String>> fallback = dialogues.get("en_us");
        if (fallback == null) fallback = DefaultChat.getDefaultChat().get("en_us");
        Map<NpcChat.ChatReason, List<String>> localized = new EnumMap<>(NpcChat.ChatReason.class);
        fallback.forEach((reason, lines) -> localized.put(reason, new ArrayList<>(lines)));
        dialogues.put(language, localized);
        return localized;
    }

    public Map<NpcChat.ChatReason, List<String>> getTranslatedDialogues(String language) {
        return getDialoguesForLanguage(language);
    }

    public NbtCompound saveDialogues() {
        NbtCompound main = new NbtCompound();

        NbtCompound langs = new NbtCompound();
        for (Map.Entry<String, Map<NpcChat.ChatReason, List<String>>> langEntry : dialogues.entrySet()) {
            NbtCompound langCompound = new NbtCompound();
            for (Map.Entry<NpcChat.ChatReason, List<String>> reasonEntry : langEntry.getValue().entrySet()) {
                NbtList list = new NbtList();
                for (String msg : reasonEntry.getValue()) {
                    list.add(NbtString.of(msg));
                }
                langCompound.put(reasonEntry.getKey().getName(), list);
            }
            langs.put(langEntry.getKey(), langCompound);
        }
        main.put("Languages", langs);

        NbtCompound customCompound = new NbtCompound();
        for (Map.Entry<NpcChat.ChatReason, List<String>> entry : customDialogues.entrySet()) {
            NbtList list = new NbtList();
            for (String msg : entry.getValue()) {
                list.add(NbtString.of(msg));
            }
            customCompound.put(entry.getKey().getName(), list);
        }
        main.put("CustomDialogues", customCompound);

        return main;
    }

    public void setFromNbt(NbtCompound nbt) {
        customDialogues.clear();
        NpcNbt.read(nbt, "CustomDialogues", Dialogue.LanguageDialogue.CODEC).ifPresent(saved ->
                saved.languageDialogue().forEach((reason, lines) -> customDialogues.put(reason, new ArrayList<>(lines.sayings()))));
        Optional<Dialogue.Dialogues> dialoguesOptional = NpcNbt.read(nbt, "dialogues", Dialogue.Dialogues.CODEC);
        if (dialoguesOptional.isEmpty()) {
            if (nbt.get("dialogues") instanceof NbtCompound saved) loadLegacyDialogues(saved);
            if (dialogues.isEmpty()) dialogues.putAll(DefaultChat.getDefaultChat());
            return;
        }

        Dialogue.Dialogues d = dialoguesOptional.get();
        Map<String, Map<NpcChat.ChatReason, List<String>>> chats = new HashMap<>();
        d.dialogues().forEach((lang, languageDialogue) -> {
            Map<NpcChat.ChatReason, List<String>> perReason = new EnumMap<>(NpcChat.ChatReason.class);
            languageDialogue.languageDialogue().forEach((reason, chatReasonDialogue) ->
                    perReason.put(reason, new ArrayList<>(chatReasonDialogue.sayings())));
            chats.put(lang, perReason);
        });

        this.dialogues.clear();
        this.dialogues.putAll(chats);

        if (this.dialogues.isEmpty()) this.dialogues.putAll(DefaultChat.getDefaultChat());
    }

    private void loadLegacyDialogues(NbtCompound saved) {
        // Older 1.21.4 saves put language entries directly under "dialogues".
        NbtCompound languages = saved.get("Languages") instanceof NbtCompound wrapped ? wrapped : saved;
        Map<String, Map<NpcChat.ChatReason, List<String>>> loaded = new HashMap<>();
        for (String language : languages.getKeys()) {
            if (language.equals("CustomDialogues") || !(languages.get(language) instanceof NbtCompound lines)) continue;
            Map<NpcChat.ChatReason, List<String>> perReason = new EnumMap<>(NpcChat.ChatReason.class);
            loadLegacyLines(lines, perReason);
            if (!perReason.isEmpty()) loaded.put(language, perReason);
        }
        if (!loaded.isEmpty()) setDialogues(loaded);
        if (saved.get("CustomDialogues") instanceof NbtCompound lines) loadLegacyLines(lines, customDialogues);
    }

    private void loadLegacyLines(NbtCompound saved, Map<NpcChat.ChatReason, List<String>> destination) {
        for (NpcChat.ChatReason reason : NpcChat.ChatReason.values()) {
            NpcNbt.read(saved, reason.getName(), Codec.STRING.listOf())
                    .ifPresent(lines -> destination.putIfAbsent(reason, new ArrayList<>(lines)));
        }
    }

    public Map<String, Map<NpcChat.ChatReason, List<String>>> getDialogues() {
        return dialogues;
    }

    public void setDialogues(Map<String, Map<NpcChat.ChatReason, List<String>>> newDialogues) {
        dialogues.clear();
        dialogues.putAll(newDialogues);
    }

    public Map<NpcChat.ChatReason, List<String>> getCustomDialogues() {
        return customDialogues;
    }

    public void setCustomDialogues(Map<NpcChat.ChatReason, List<String>> map) {
        customDialogues.clear();
        customDialogues.putAll(map);
    }

    public void markDialoguesDirty() {
        if (npc.getWorld() instanceof ServerWorld) syncDialoguesTo(PlayerLookup.tracking(npc));
    }

    public void syncDialoguesTo(ServerPlayerEntity player) {
        syncDialoguesTo(List.of(player));
    }

    private void syncDialoguesTo(Collection<ServerPlayerEntity> players) {
        var recipients = players.stream().filter(player -> ServerPlayNetworking.canSend(player, DialogueSyncPayload.TYPE)).toList();
        if (recipients.isEmpty()) return;

        try {
            var payload = new DialogueSyncPayload(npc.getId(), dialogues, customDialogues);
            recipients.forEach(player -> ServerPlayNetworking.send(player, payload));
        } catch (IOException e) {
            CiviliansMod.LOGGER.error("[CiviliansMod] Failed to sync dialogues for NPC {}", npc.getUuid(), e);
        }
    }

    public void updateDialoguesForLanguage(String language, Map<NpcChat.ChatReason, List<String>> newDialogues) {
        this.dialogues.put(language, new HashMap<>(newDialogues));
        markDialoguesDirty();
    }

    public void updateDialogueForLanguageAndReason(String language, NpcChat.ChatReason reason, List<String> messages) {
        this.dialogues.computeIfAbsent(language, k -> new EnumMap<>(NpcChat.ChatReason.class))
                .put(reason, new ArrayList<>(messages));
        markDialoguesDirty();
    }

    public void addLanguage(String language, Map<NpcChat.ChatReason, List<String>> dialogues) {
        this.dialogues.put(language, new HashMap<>(dialogues));
        markDialoguesDirty();
    }

    public void removeLanguage(String language) {
        this.dialogues.remove(language);
        markDialoguesDirty();
    }

    public Set<String> getAvailableLanguages() {
        return dialogues.keySet();
    }

    public boolean hasLanguage(String language) {
        return dialogues.containsKey(language) && !dialogues.get(language).isEmpty();
    }

    public void setLanguageMap(Map<String, Map<NpcChat.ChatReason, List<String>>> newLanguageMap) {
        this.dialogues.clear();
        this.dialogues.putAll(newLanguageMap);
        markDialoguesDirty();
    }

    public static @NotNull BiConsumer<String, Map<NpcChat.ChatReason, List<String>>> getManageCompoundSave(NbtCompound mainCompound) {
        return (language, reasonToMessagesMap) -> {
            NbtCompound languageCompound = new NbtCompound();
            reasonToMessagesMap.forEach((reason, messages) -> {
                NbtList messageList = new NbtList();
                messages.forEach(message -> messageList.add(NbtString.of(message)));
                languageCompound.put(reason.getName(), messageList);
            });
            mainCompound.put(language, languageCompound);
        };
    }
}
