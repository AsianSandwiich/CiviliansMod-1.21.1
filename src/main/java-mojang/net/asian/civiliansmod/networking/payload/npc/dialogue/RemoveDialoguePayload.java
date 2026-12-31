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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record RemoveDialoguePayload(UUID npcUuid, String language, String reason, String dialogue, boolean customMode) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RemoveDialoguePayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "remove_dialogue"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RemoveDialoguePayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RemoveDialoguePayload::npcUuid,
            ByteBufCodecs.STRING_UTF8, RemoveDialoguePayload::language,
            ByteBufCodecs.STRING_UTF8, RemoveDialoguePayload::reason,
            ByteBufCodecs.STRING_UTF8, RemoveDialoguePayload::dialogue,
            ByteBufCodecs.BOOL, RemoveDialoguePayload::customMode,
            RemoveDialoguePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static void handlePacket(RemoveDialoguePayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        Entity entity = player.level().getEntity(payload.npcUuid);
        if (!(entity instanceof NPCEntity npc)) return;

        NpcChat.ChatReason chatReason = null;
        for (NpcChat.ChatReason reason : NpcChat.ChatReason.values()) {
            if (reason.getName().equalsIgnoreCase(payload.reason)) {
                chatReason = reason;
                break;
            }
        }
        if (chatReason == null) {
            CiviliansMod.LOGGER.warn("[CiviliansMod] Unknown ChatReason '{}'", payload.reason);
            return;
        }

            if (payload.customMode) {
                // Remove from custom dialogues
                List<String> dialogues = npc.getChatManager()
                        .getCustomDialogues()
                        .computeIfAbsent(chatReason, (o) -> new ArrayList<>());
                dialogues.remove(payload.dialogue);
            } else {
                // Remove from language dialogues
                List<String> dialogues = npc.getChatManager()
                        .getTranslatedDialogues(payload.language)
                        .computeIfAbsent(chatReason, (o) -> new ArrayList<>());
                dialogues.remove(payload.dialogue);
            }

            npc.getChatManager().markDialoguesDirty(player.getUUID());
        }
    }