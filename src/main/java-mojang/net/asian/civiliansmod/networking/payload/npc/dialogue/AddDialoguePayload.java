package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import java.util.ArrayList;
import java.util.UUID;

public record AddDialoguePayload(UUID npcUuid, String chatReason, String language, String dialogue, boolean customMode) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AddDialoguePayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "npc_dialogue_add"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AddDialoguePayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AddDialoguePayload::npcUuid,
            ByteBufCodecs.STRING_UTF8, AddDialoguePayload::chatReason,
            ByteBufCodecs.STRING_UTF8, AddDialoguePayload::language,
            ByteBufCodecs.STRING_UTF8, AddDialoguePayload::dialogue,
            ByteBufCodecs.BOOL, AddDialoguePayload::customMode,
            AddDialoguePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;

        var chatManager = entity.getChatManager();
        NpcChat.ChatReason reason;

        try {
            reason = NpcChat.ChatReason.valueOf(chatReason);
        } catch (IllegalArgumentException e) {
            CiviliansMod.LOGGER.error("[CiviliansMod] Invalid ChatReason '{}' for NPC {}", chatReason, npcUuid, e);
            return;
        }

        if (customMode) {
            // Add to custom dialogues
            chatManager.getCustomDialogues()
                    .computeIfAbsent(reason, r -> new ArrayList<>())
                    .add(dialogue);
            CiviliansMod.LOGGER.info("[CiviliansMod] Added custom dialogue '{}' for NPC {} [{}]", dialogue, npcUuid, reason);

        } else {
            // Add to normal dialogues for the given language
            chatManager.getTranslatedDialogues(language)
                    .computeIfAbsent(reason, r -> new ArrayList<>())
                    .add(dialogue);
            CiviliansMod.LOGGER.info("[CiviliansMod] Added dialogue '{}' for NPC {} [{} | lang={}]", dialogue, npcUuid, reason, language);

        }
        entity.getChatManager().markDialoguesDirty(context.player().getUUID());
    }
}