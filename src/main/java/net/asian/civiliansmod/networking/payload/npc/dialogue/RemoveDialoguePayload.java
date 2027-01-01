package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record RemoveDialoguePayload(UUID npcUuid, String language, String reason, String dialogue, boolean customMode) implements FabricPacket {
    public static final PacketType<RemoveDialoguePayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "remove_dialogue"), RemoveDialoguePayload::read);

    private static RemoveDialoguePayload read(PacketByteBuf buf) {
        return new RemoveDialoguePayload(buf.readUuid(), buf.readString(), buf.readString(),
                buf.readString(), buf.readBoolean());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
        buf.writeString(language);
        buf.writeString(reason);
        buf.writeString(dialogue);
        buf.writeBoolean(customMode);
    }

    @Override
    public PacketType<RemoveDialoguePayload> getType() {
        return TYPE;
    }

    public static void handlePacket(RemoveDialoguePayload payload, ServerPlayerEntity player, PacketSender responseSender) {
        Entity entity = player.getServerWorld().getEntity(payload.npcUuid);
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

            npc.getChatManager().markDialoguesDirty();
        }
    }