package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.input.MouseButtonEvent;
import net.asian.civiliansmod.CiviliansMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class OpenWidget extends Button {
    int baseY;
    final Identifier OPEN = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/open_arrow.png");
    final Identifier OPEN_HOVERED = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/open_arrow_hover.png");
    final Identifier CLOSE = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/close_arrow.png");
    final Identifier CLOSE_HOVERED = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/close_arrow_hover.png");
    ChatReasonEntryScrollContainer scrollWidget;

    protected OpenWidget(int x, int y, int width, int height, ChatReasonEntryScrollContainer scrollWidget, OnPress onPress) {
        super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
        this.scrollWidget = scrollWidget;
        this.baseY = y;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        this.baseY = this.getY();
        if(!scrollWidget.open)
            this.setY(baseY + 1);

        if (isMouseOver(mouseX, mouseY)) {
            context.blit(GuiPipeline.TEXTURED, scrollWidget.open ? OPEN_HOVERED : CLOSE_HOVERED, this.getX(), this.getY() , 0, 0,  this.width, this.height, this.width, this.height);
        } else {
            context.blit(GuiPipeline.TEXTURED,scrollWidget.open ? OPEN : CLOSE, this.getX(), this.getY(), 0, 0,  this.width, this.height, this.width, this.height);
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.active
                && this.visible
                && mouseX >= (double)this.getX() + 2
                && mouseY >= (double)this.getY() + 2
                && mouseX < (double)(this.getX() + this.width) - 2
                && mouseY < (double)(this.getY() + this.height) - 2;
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
