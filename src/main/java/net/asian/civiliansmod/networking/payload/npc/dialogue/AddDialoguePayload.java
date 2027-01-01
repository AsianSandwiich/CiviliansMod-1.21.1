package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.UUID;

public record AddDialoguePayload(UUID npcUuid, String chatReason, String language, String dialogue, boolean customMode) implements FabricPacket {
    public static final PacketType<AddDialoguePayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "npc_dialogue_add"), AddDialoguePayload::read);

    private static AddDialoguePayload read(PacketByteBuf buf) {
        return new AddDialoguePayload(buf.readUuid(), buf.readString(), buf.readString(),
                buf.readString(), buf.readBoolean());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
        buf.writeString(chatReason);
        buf.writeString(language);
        buf.writeString(dialogue);
        buf.writeBoolean(customMode);
    }

    @Override
    public PacketType<AddDialoguePayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        ServerWorld world = player.getServerWorld();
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
        entity.getChatManager().markDialoguesDirty();
    }
}