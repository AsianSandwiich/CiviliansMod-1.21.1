package net.asian.civiliansmod.networking.payload.npc.dialogue;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Uuids;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.UUID;

public record DeleteSelectedDialoguesPayload(UUID npcUuid, String language, List<Selection> selections)
        implements CustomPayload {
    public static final int MAX_SELECTIONS = 2048;
    public static final Id<DeleteSelectedDialoguesPayload> ID = new Id<>(
            Identifier.of(CiviliansMod.MOD_ID, "delete_selected_dialogues"));

    public record Selection(NpcChat.ChatReason reason, boolean legacyCustom, int index, String text) {
        private static final PacketCodec<RegistryByteBuf, Selection> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING.xmap(NpcChat.ChatReason::valueOf, NpcChat.ChatReason::name), Selection::reason,
                PacketCodecs.BOOLEAN, Selection::legacyCustom,
                PacketCodecs.VAR_INT, Selection::index,
                PacketCodecs.STRING, Selection::text,
                Selection::new
        );
    }

    public static final PacketCodec<RegistryByteBuf, DeleteSelectedDialoguesPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, DeleteSelectedDialoguesPayload::npcUuid,
            PacketCodecs.STRING, DeleteSelectedDialoguesPayload::language,
            Selection.CODEC.collect(PacketCodecs.toList(MAX_SELECTIONS)), DeleteSelectedDialoguesPayload::selections,
            DeleteSelectedDialoguesPayload::new
    );

    @Override
    public Id<DeleteSelectedDialoguesPayload> getId() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().getServerWorld().getEntity(npcUuid) instanceof NPCEntity npc) || selections.isEmpty()) return;

        var chat = npc.getChatManager();
        var translated = chat.getTranslatedDialogues(language);
        var indices = new HashMap<DialogueGroup, NavigableSet<Integer>>();
        for (Selection selection : selections) {
            var lines = selection.legacyCustom() ? chat.getCustomDialogues().get(selection.reason()) : translated.get(selection.reason());
            int index = selection.index();

            // Refresh a stale editor without deleting any rows from the newer list.
            if (lines == null || index < 0 || index >= lines.size() || !lines.get(index).equals(selection.text())) {
                chat.markDialoguesDirty(null);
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
        chat.markDialoguesDirty(null);
    }

    private record DialogueGroup(NpcChat.ChatReason reason, boolean legacyCustom) {}
}
