package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.input.MouseButtonEvent;
import net.asian.civiliansmod.chat.NpcChat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class AbstractDialogueEntry extends Button {
    NpcChat.ChatReason chatReason;

    protected AbstractDialogueEntry(int x, int y, int width, int height,  NpcChat.ChatReason chatReason, OnPress onPress) {
        super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
        this.chatReason = chatReason;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        int x = getX();
        int y = getY();
        int color = 0;
        if (isMouseOver(mouseX, mouseY)) {
            color = ARGB.colorFromFloat(0.75f, 0.75f, 0.75f, 0.75f);
        }else{
            color = ARGB.colorFromFloat(1.0f, 1.0f, 1.0f, 1.0f);
        }
        context.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("widget/button"), x, y, 112, 12, color);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (this.active && this.visible && this.isMouseOver(mouseX, mouseY)) {
            this.onPress.onPress(this);
            return true;
        }
        return false;
    }
}
