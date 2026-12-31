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
import java.util.List;
import java.util.UUID;

public record EditDialoguePayload(UUID npcUuid, String language, String chatReason, int index,
                                  String newDialogue, boolean customMode) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EditDialoguePayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "npc_dialogue_edit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EditDialoguePayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, EditDialoguePayload::npcUuid,
            ByteBufCodecs.STRING_UTF8, EditDialoguePayload::language,
            ByteBufCodecs.STRING_UTF8, EditDialoguePayload::chatReason,
            ByteBufCodecs.INT, EditDialoguePayload::index,
            ByteBufCodecs.STRING_UTF8, EditDialoguePayload::newDialogue,
            ByteBufCodecs.BOOL, EditDialoguePayload::customMode,
            EditDialoguePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ServerPlayNetworking.Context context) {
        if (!(context.player().level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(this.npcUuid) instanceof NPCEntity entity)) return;

        String lang = this.language;
        NpcChat.ChatReason reason = NpcChat.ChatReason.valueOf(chatReason);
        if (customMode) {
            List<String> list = entity.getChatManager()
                    .getCustomDialogues()
                    .computeIfAbsent(reason, r -> new ArrayList<>());
            while (list.size() <= index) {
                list.add("...");
            }
            list.set(index, newDialogue);
        } else {
            List<String> list = entity.getChatManager().getTranslatedDialogues(lang)
                    .computeIfAbsent(reason, key -> new ArrayList<>());

            while (list.size() <= index) {
                list.add("...");
            }
            list.set(index, newDialogue);
        }

        entity.getChatManager().markDialoguesDirty(context.player().getUUID());
    }
}
