package net.asian.civiliansmod.gui.widgets;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

@SuppressWarnings("unused")
@Environment(EnvType.CLIENT)
public class TextButtonWidget extends ButtonWidget {
    int textColor = 0xFFFFFF;
    int buttonColor = 0xFFFFFF;

    public TextButtonWidget(int x, int y, int width, int height, Text text, PressAction onPress) {
        super(x, y, width, height, text, onPress, DEFAULT_NARRATION_SUPPLIER);
    }

    public TextButtonWidget(int x, int y, int width, int height, Text text, PressAction onPress, int textColor) {
        super(x, y, width, height, text, onPress, DEFAULT_NARRATION_SUPPLIER);
        this.textColor = textColor;
    }

    public TextButtonWidget(int x, int y, int width, int height, Text text, PressAction onPress, int textColor, int buttonColor) {
        super(x, y, width, height, text, onPress, DEFAULT_NARRATION_SUPPLIER);
        this.textColor = textColor;
        this.buttonColor = buttonColor;
    }


    public void setColor(int color) {
        this.textColor = color;
    }

    @Override
    public void drawMessage(DrawContext context, TextRenderer textRenderer, int color) {
        int labelColor = active ? (color & 0xFF000000) | (textColor & 0xFFFFFF) : color;
        int labelWidth = textRenderer.getWidth(getMessage());
        int availableWidth = getWidth() - 4;
        if (labelWidth <= availableWidth || availableWidth <= 0) {
            super.drawMessage(context, textRenderer, labelColor);
            return;
        }

        float scale = (float) availableWidth / labelWidth;
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(getX() + getWidth() / 2.0F, getY() + getHeight() / 2.0F, 0);
        matrices.scale(scale, scale, 1);
        context.drawCenteredTextWithShadow(textRenderer, getMessage(), 0, -(textRenderer.fontHeight / 2), labelColor);
        matrices.pop();
    }

}
