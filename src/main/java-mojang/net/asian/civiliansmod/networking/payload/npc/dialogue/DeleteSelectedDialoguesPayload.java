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

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.UUID;

public record DeleteSelectedDialoguesPayload(UUID npcUuid, String language, List<Selection> selections)
        implements CustomPacketPayload {
    public static final int MAX_SELECTIONS = 2048;
    public static final Type<DeleteSelectedDialoguesPayload> ID = new Type<>(
            Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "delete_selected_dialogues"));

    public record Selection(NpcChat.ChatReason reason, boolean legacyCustom, int index, String text) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Selection> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.map(NpcChat.ChatReason::valueOf, NpcChat.ChatReason::name), Selection::reason,
                ByteBufCodecs.BOOL, Selection::legacyCustom,
                ByteBufCodecs.VAR_INT, Selection::index,
                ByteBufCodecs.STRING_UTF8, Selection::text,
                Selection::new
        );
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, DeleteSelectedDialoguesPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, DeleteSelectedDialoguesPayload::npcUuid,
            ByteBufCodecs.STRING_UTF8, DeleteSelectedDialoguesPayload::language,
            Selection.CODEC.apply(ByteBufCodecs.list(MAX_SELECTIONS)), DeleteSelectedDialoguesPayload::selections,
            DeleteSelectedDialoguesPayload::new
    );

    @Override
    public Type<DeleteSelectedDialoguesPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level().getEntity(npcUuid) instanceof NPCEntity npc) || selections.isEmpty()) return;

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
