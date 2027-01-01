package net.asian.civiliansmod.gui.widgets;

import net.asian.civiliansmod.chat.NpcChat;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;

public class AbstractDialogueEntry extends ButtonWidget {
    NpcChat.ChatReason chatReason;

    protected AbstractDialogueEntry(int x, int y, int width, int height,  NpcChat.ChatReason chatReason, PressAction onPress) {
        super(x, y, width, height, net.minecraft.text.Text.empty(), onPress, DEFAULT_NARRATION_SUPPLIER);
        this.chatReason = chatReason;
    }

    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
        render(context, getX(), getY(), mouseX, mouseY, isMouseOver(mouseX, mouseY), delta);
    }

    public void render(DrawContext context, int x, int y, int mouseX, int mouseY, boolean hovered, float delta) {
        int color = 0;
        if (isMouseOver(mouseX, mouseY)) {
            color = ColorHelper.fromFloats(0.75f, 0.75f, 0.75f, 0.75f);
        }else{
            color = ColorHelper.fromFloats(1.0f, 1.0f, 1.0f, 1.0f);
        }
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, Identifier.ofVanilla("widget/button"), x, y, 112, 12, color);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        if (this.active && this.visible && this.isMouseOver(mouseX, mouseY)) {
            this.onPress.onPress(this);
            return true;
        }
        return false;
    }
}
