package net.asian.civiliansmod.gui;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.widgets.TextButtonWidget;
import net.asian.civiliansmod.networking.payload.npc.dialogue.AddDialoguePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class AddDialogueScreen extends AbstractDialogueEditionScreen {

    private final boolean customMode;

    public AddDialogueScreen(NPCEntity npc, String text, NpcChat.ChatReason reason, CustomChatScreen parent, boolean customMode) {
        super(npc, text, reason, parent);
        this.customMode = customMode;
    }

    @Override
    protected void init() {
        int x = width / 2;
        int y = height / 2;
        super.init();
        TextButtonWidget addButton = new TextButtonWidget(x + 6, y + 30, 60, 15, Component.translatable("civilians.gui.add"), button -> {
            String language = Minecraft.getInstance().getLanguageManager().getSelected();

            String input = this.textFieldWidget.getValue().trim();
            if (input.isEmpty()) {
                return; // no space in input
            }

            if (customMode) {
                npc.getChatManager().getCustomDialogues().computeIfAbsent(reason, r -> new ArrayList<>()).add(input);
            } else {
                Map<NpcChat.ChatReason, List<String>> langMap = npc.getChatManager().getTranslatedDialogues(language);
                langMap.computeIfAbsent(reason, key -> new ArrayList<>()).add(input);
            }

            parent.fullInit();
            AddDialoguePayload payload = new AddDialoguePayload(npc.getUUID(), reason.toString(), language, input, customMode);
            ClientPlayNetworking.send(payload);
            Minecraft.getInstance().gui.setScreen(parent);
        }, 0xFFFFFF, 0xFF00FF00);

        addRenderableWidget(addButton);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        int x = width / 2;
        int y = height / 2;
        context.centeredText(this.minecraft.font, Component.translatable("civilians.gui.add_dialogue"), x, y - 15, 0xFFFFFF);
    }
}