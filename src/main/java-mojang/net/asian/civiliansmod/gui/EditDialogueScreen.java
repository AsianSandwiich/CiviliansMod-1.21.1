package net.asian.civiliansmod.gui;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.widgets.TextButtonWidget;
import net.asian.civiliansmod.networking.payload.npc.dialogue.EditDialoguePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class EditDialogueScreen extends AbstractDialogueEditionScreen {
    int index;
    boolean customMode;

    public EditDialogueScreen(NPCEntity npc, String text, NpcChat.ChatReason reason, int index, CustomChatScreen parent, boolean customMode) {
        super(npc, text, reason, parent);
        this.index = index;
        this.customMode = customMode;
    }

    @Override
    protected void init() {
        int x = width / 2;
        int y = height / 2;
        super.init();
        TextButtonWidget saveButton = new TextButtonWidget(x + 6, y + 30, 60, 15, Component.translatable("civilians.gui.save"), button -> {
            String language = Minecraft.getInstance().getLanguageManager().getSelected();

            String input = this.textFieldWidget.getValue().trim();
            if (input.isEmpty()) return;

            if (customMode) {
                // custom dialogues
                List<String> list = npc.getChatManager()
                        .getCustomDialogues()
                        .computeIfAbsent(reason, r -> new ArrayList<>(Collections.singletonList("...")));
                while (list.size() <= index) {
                    list.add("...");
                }
                list.set(index, input);
            } else {
                // language dialogue
                Map<NpcChat.ChatReason, List<String>> langMap = npc.getChatManager().getTranslatedDialogues(language);
                List<String> list = langMap.computeIfAbsent(reason, key -> new ArrayList<>());
                while (list.size() <= index) {
                    list.add("...");
                }
                list.set(index, input);
            }
            parent.fullInit();
            EditDialoguePayload payload = new EditDialoguePayload(npc.getUUID(), language, reason.toString(), index, input, customMode);
            ClientPlayNetworking.send(payload);
            Minecraft.getInstance().gui.setScreen(parent);
        }, 0xFFFFFF, 0xFF00FF00);
        addRenderableWidget(saveButton);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        int x = width / 2;
        int y = height / 2;
        context.centeredText(this.minecraft.font, Component.translatable("civilians.gui.edit_dialogue"), x, y - 15, 0xFFFFFF);
    }
}
