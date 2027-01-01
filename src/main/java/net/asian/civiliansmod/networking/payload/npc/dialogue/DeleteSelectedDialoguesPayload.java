package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.UUID;

public record DeleteSelectedDialoguesPayload(UUID npcUuid, String language, List<Selection> selections)
        implements FabricPacket {
    public static final int MAX_SELECTIONS = 2048;
    private static final int MAX_PACKET_BYTES = 32767;
    public static final PacketType<DeleteSelectedDialoguesPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "delete_selected_dialogues"), DeleteSelectedDialoguesPayload::read);

    public record Selection(NpcChat.ChatReason reason, boolean legacyCustom, int index, String text) {}

    private static DeleteSelectedDialoguesPayload read(PacketByteBuf buf) {
        UUID npcUuid = buf.readUuid();
        String language = buf.readString();
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_SELECTIONS) {
            throw new IllegalArgumentException("Invalid dialogue selection count: " + count);
        }
        List<Selection> selections = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            selections.add(new Selection(NpcChat.ChatReason.valueOf(buf.readString()),
                    buf.readBoolean(), buf.readVarInt(), buf.readString()));
        }
        return new DeleteSelectedDialoguesPayload(npcUuid, language, selections);
    }

    public boolean fitsPacket() {
        if (selections.size() > MAX_SELECTIONS) return false;
        PacketByteBuf buffer = PacketByteBufs.create();
        try {
            write(buffer);
            return buffer.readableBytes() <= MAX_PACKET_BYTES;
        } finally {
            buffer.release();
        }
    }

    @Override
    public void write(PacketByteBuf buf) {
        if (selections.size() > MAX_SELECTIONS) {
            throw new IllegalArgumentException("Too many dialogue selections");
        }
        buf.writeUuid(npcUuid);
        buf.writeString(language);
        buf.writeVarInt(selections.size());
        for (Selection selection : selections) {
            buf.writeString(selection.reason().name());
            buf.writeBoolean(selection.legacyCustom());
            buf.writeVarInt(selection.index());
            buf.writeString(selection.text());
        }
    }

    @Override
    public PacketType<DeleteSelectedDialoguesPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ServerPlayerEntity player, PacketSender responseSender) {
        if (!(player.getServerWorld().getEntity(npcUuid) instanceof NPCEntity npc) || selections.isEmpty()) return;

        var chat = npc.getChatManager();
        var translated = chat.getTranslatedDialogues(language);
        var indices = new HashMap<DialogueGroup, NavigableSet<Integer>>();
        for (Selection selection : selections) {
            var lines = selection.legacyCustom() ? chat.getCustomDialogues().get(selection.reason()) : translated.get(selection.reason());
            int index = selection.index();

            // Refresh a stale editor without deleting any rows from the newer list.
            if (lines == null || index < 0 || index >= lines.size() || !lines.get(index).equals(selection.text())) {
                chat.markDialoguesDirty();
                return;
            }
            var group = new DialogueGroup(selection.reason(), selection.legacyCustom());
            indices.computeIfAbsent(group, key -> new TreeSet<>(Comparator.reverseOrder())).add(index);
        }

        // Descending order keeps earlier indices stable while deleting later rows.
        indices.forEach((group, selected) -> {
            var lines = group.legacyCustom() ? chat.getCustomDialogues().get(group.reason()) : translated.get(group.reason());
            selected.forEach(index -> lines.remove(index.intValue()));
        });
        chat.markDialoguesDirty();
    }

    private record DialogueGroup(NpcChat.ChatReason reason, boolean legacyCustom) {}
}
