package net.asian.civiliansmod.gui;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.widgets.TextButtonWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class AbstractDialogueEditionScreen extends Screen {
    String text;
    EditBox textFieldWidget;
    CustomChatScreen parent;
    NpcChat.ChatReason reason;
    NPCEntity npc;

    protected AbstractDialogueEditionScreen(NPCEntity npc, String text, NpcChat.ChatReason reason, CustomChatScreen parent) {
        super(Component.literal("dialoguescreen"));
        this.npc = npc;
        this.text = text;
        this.parent = parent;
        this.reason = reason;
    }

    @Override
    protected void init() {
        int x = width / 2;
        int y = height / 2;
        super.init();
        this.textFieldWidget = new EditBox(this.minecraft.font, x - 125, y, 250, 15, Component.literal(text));
        this.textFieldWidget.setMaxLength(256);
        this.textFieldWidget.setValue(text);
        TextButtonWidget cancelButton = new TextButtonWidget(x - 66, y + 30, 60, 15, Component.translatable("civilians.gui.cancel"), button -> Minecraft.getInstance().gui.setScreen(parent), 0xFFFFFF, 0xFFFF0000);

        addRenderableWidget(textFieldWidget);
        addRenderableWidget(cancelButton);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        int x = width / 2;
        int y = height / 2;
        super.extractBackground(context);
        context.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/edit_dialogue_screen.png"), x - 150, y - 35, 0, 0, 300, 70, 300, 70);
    }
}
