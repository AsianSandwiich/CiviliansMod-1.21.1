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
import java.util.List;
import java.util.UUID;

public record EditDialoguePayload(UUID npcUuid, String language, String chatReason, int index,
                                  String newDialogue, boolean customMode, String previousDialogue) implements FabricPacket {
    public static final PacketType<EditDialoguePayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "npc_dialogue_edit"), EditDialoguePayload::read);

    private static EditDialoguePayload read(PacketByteBuf buf) {
        return new EditDialoguePayload(buf.readUuid(), buf.readString(), buf.readString(),
                buf.readInt(), buf.readString(), buf.readBoolean(), buf.readableBytes() > 0 ? buf.readString() : null);
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeUuid(npcUuid);
        buf.writeString(language);
        buf.writeString(chatReason);
        buf.writeInt(index);
        buf.writeString(newDialogue);
        buf.writeBoolean(customMode);
        if (previousDialogue != null) buf.writeString(previousDialogue);
    }

    @Override
    public PacketType<EditDialoguePayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        ServerWorld world = player.getServerWorld();
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;

        NpcChat.ChatReason reason;
        try {
            reason = NpcChat.ChatReason.valueOf(chatReason);
        } catch (IllegalArgumentException e) {
            CiviliansMod.LOGGER.warn("[CiviliansMod] Unknown ChatReason '{}'", chatReason);
            return;
        }

        var chat = entity.getChatManager();
        List<String> lines = customMode ? chat.getCustomDialogues().get(reason)
                : chat.getTranslatedDialogues(language).get(reason);
        if (lines == null || index < 0 || index >= lines.size()
                || (previousDialogue != null && !previousDialogue.equals(lines.get(index)))) {
            chat.syncDialoguesTo(player);
            return;
        }

        lines.set(index, newDialogue);
        chat.markDialoguesDirty();
    }
}
