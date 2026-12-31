package net.asian.civiliansmod.networking.payload.npc.dialogue;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import java.util.*;

public record OpenScreenDialoguesPayload(int npcId, String dialogues) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenScreenDialoguesPayload> ID = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "open_screen_dialogues"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenScreenDialoguesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, OpenScreenDialoguesPayload::npcId,
            ByteBufCodecs.STRING_UTF8, OpenScreenDialoguesPayload::dialogues,
            OpenScreenDialoguesPayload::new
    );

    public OpenScreenDialoguesPayload(int npcId, Map<String, Map<NpcChat.ChatReason, List<String>>> dialogues) {
        this(
                npcId,
                new Gson().toJson(dialogues)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public void handlePacket(ClientPlayNetworking.Context context) {
        if (!(context.player().level() instanceof Level world)) return;
        Entity entity = world.getEntity(this.npcId);
        if (!(entity instanceof NPCEntity npc)) {
            CiviliansMod.LOGGER.warn("[CiviliansMod] Entity with id {} is not an NPCEntity!", npcId);
            return;
        }

        var type = new TypeToken<Map<String, Map<NpcChat.ChatReason, List<String>>>>() {}.getType();
        Map<String, Map<NpcChat.ChatReason, List<String>>> dialogueMap = new Gson().fromJson(dialogues, type);

        npc.getChatManager().setDialogues(dialogueMap);
        npc.dialoguesReceived = true;

        CiviliansMod.LOGGER.info("[CiviliansMod] Dialogues received for NPC {}", npcId);

        Minecraft.getInstance().execute(() -> {
            if (Minecraft.getInstance().gui.screen() instanceof CustomChatScreen screen && screen.isForNpc(npcId)) {
                CiviliansMod.LOGGER.info("[CiviliansMod] Initializing CustomChatScreen after dialogue sync for NPC {}", npcId);
                screen.fullInit(); // refresh entries
            } else {
                CiviliansMod.LOGGER.info("[CiviliansMod] Dialogues received but CustomChatScreen not open yet for NPC {}", npcId);
            }
        });
    }
}
