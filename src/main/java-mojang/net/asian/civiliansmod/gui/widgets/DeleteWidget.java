package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.input.MouseButtonEvent;
import net.asian.civiliansmod.CiviliansMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class DeleteWidget extends Button {
    Identifier BUTTON = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/delete_button.png");
    Identifier BUTTON_HOVERED = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/delete_button_hover.png");

    protected DeleteWidget(int x, int y, int width, int height, OnPress onPress) {
        super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        if (isMouseOver(mouseX, mouseY)) {
            context.blit(GuiPipeline.TEXTURED, BUTTON_HOVERED, this.getX(), this.getY(), 0, 0,  this.width, this.height, this.width, this.height, 0xFFFF0000);
        } else {
            context.blit(GuiPipeline.TEXTURED, BUTTON, this.getX(), this.getY(), 0, 0,  this.width, this.height, this.width, this.height);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (this.isMouseOver(mouseX, mouseY)) {
            this.onPress.onPress(this);
            return true;
        }
        return false;
    }
}
