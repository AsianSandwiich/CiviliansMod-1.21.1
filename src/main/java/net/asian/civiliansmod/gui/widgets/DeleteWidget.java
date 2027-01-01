package net.asian.civiliansmod.gui.widgets;

import net.asian.civiliansmod.CiviliansMod;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.util.Identifier;

public class DeleteWidget extends ButtonWidget {
    Identifier BUTTON = Identifier.of(CiviliansMod.MOD_ID, "textures/gui/delete_button.png");
    Identifier BUTTON_HOVERED = Identifier.of(CiviliansMod.MOD_ID, "textures/gui/delete_button_hover.png");

    protected DeleteWidget(int x, int y, int width, int height, PressAction onPress) {
        super(x, y, width, height, net.minecraft.text.Text.empty(), onPress, DEFAULT_NARRATION_SUPPLIER);
    }

    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
        if (isMouseOver(mouseX, mouseY)) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, BUTTON_HOVERED, this.getX(), this.getY(), 0, 0,  this.width, this.height, this.width, this.height, 0xFFFF0000);
        } else {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, BUTTON, this.getX(), this.getY(), 0, 0,  this.width, this.height, this.width, this.height);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        if (this.isMouseOver(mouseX, mouseY)) {
            this.onPress.onPress(this);
            return true;
        }
        return false;
    }
}
