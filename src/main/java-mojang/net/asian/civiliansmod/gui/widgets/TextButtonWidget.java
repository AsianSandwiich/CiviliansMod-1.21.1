package net.asian.civiliansmod.gui.widgets;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

@SuppressWarnings("unused")
@Environment(EnvType.CLIENT)
public class TextButtonWidget extends Button {
    int textColor = 0xFFFFFF;
    int buttonColor = 0xFFFFFF;

    private static final WidgetSprites TEXTURES = new WidgetSprites(
            Identifier.parse("widget/button"), Identifier.parse("widget/button_disabled"), Identifier.parse("widget/button_highlighted")
    );

    public TextButtonWidget(int x, int y, int width, int height, Component text, OnPress onPress) {
        super(x, y, width, height, text, onPress, DEFAULT_NARRATION);
    }

    public TextButtonWidget(int x, int y, int width, int height, Component text, OnPress onPress, int textColor) {
        super(x, y, width, height, text, onPress, DEFAULT_NARRATION);
        this.textColor = textColor;
    }

    public TextButtonWidget(int x, int y, int width, int height, Component text, OnPress onPress, int textColor, int buttonColor) {
        super(x, y, width, height, text, onPress, DEFAULT_NARRATION);
        this.textColor = textColor;
        this.buttonColor = buttonColor;
    }

    public void setColor(int color) {
        this.textColor = color;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        Minecraft client = Minecraft.getInstance();
        context.blitSprite(GuiPipeline.TEXTURED, TEXTURES.get(this.active, this.isHighlighted()), this.getX(), this.getY(), this.getWidth(), this.getHeight());
        int i = this.active ? textColor & 0xFFFFFF : 10526880;
        context.centeredText(client.font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, i | Mth.ceil(this.alpha * 255.0F) << 24);
    }

}
