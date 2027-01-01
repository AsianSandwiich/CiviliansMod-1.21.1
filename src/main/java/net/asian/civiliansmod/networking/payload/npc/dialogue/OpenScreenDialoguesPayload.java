package net.asian.civiliansmod.networking.payload.npc.dialogue;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import java.util.*;

public record OpenScreenDialoguesPayload(int npcId, String dialogues) implements FabricPacket {
    public static final PacketType<OpenScreenDialoguesPayload> TYPE = PacketType.create(
            new Identifier(CiviliansMod.MOD_ID, "open_screen_dialogues"), OpenScreenDialoguesPayload::read);

    private static OpenScreenDialoguesPayload read(PacketByteBuf buf) {
        return new OpenScreenDialoguesPayload(buf.readInt(), buf.readString());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(npcId);
        buf.writeString(dialogues);
    }

    public OpenScreenDialoguesPayload(int npcId, Map<String, Map<NpcChat.ChatReason, List<String>>> dialogues) {
        this(
                npcId,
                new Gson().toJson(dialogues)
        );
    }

    @Override
    public PacketType<OpenScreenDialoguesPayload> getType() {
        return TYPE;
    }

    public void handlePacket(ClientPlayerEntity player, PacketSender responseSender) {
        World world = player.getWorld();
        Entity entity = world.getEntityById(this.npcId);
        if (!(entity instanceof NPCEntity npc)) {
            CiviliansMod.LOGGER.warn("[CiviliansMod] Entity with id {} is not an NPCEntity!", npcId);
            return;
        }

        var type = new TypeToken<Map<String, Map<NpcChat.ChatReason, List<String>>>>() {}.getType();
        Map<String, Map<NpcChat.ChatReason, List<String>>> dialogueMap = new Gson().fromJson(dialogues, type);

        npc.getChatManager().setDialogues(dialogueMap);
        npc.dialoguesReceived = true;

        CiviliansMod.LOGGER.info("[CiviliansMod] Dialogues received for NPC {}", npcId);

        MinecraftClient.getInstance().execute(() -> {
            if (MinecraftClient.getInstance().currentScreen instanceof CustomChatScreen screen && screen.isForNpc(npcId)) {
                CiviliansMod.LOGGER.info("[CiviliansMod] Initializing CustomChatScreen after dialogue sync for NPC {}", npcId);
                screen.fullInit(); // refresh entries
            } else {
                CiviliansMod.LOGGER.info("[CiviliansMod] Dialogues received but CustomChatScreen not open yet for NPC {}", npcId);
            }
        });
    }
}
