package net.asian.civiliansmod.gui.widgets;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class ImageButtonWidget extends Button {
    private final Identifier image;

    public ImageButtonWidget(int x, int y, int width, int height, Identifier image, OnPress onPress) {
        super(x, y, width, height, Component.literal(""), onPress, DEFAULT_NARRATION);
        this.image = image;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        extractDefaultSprite(context);
        context.blit(
                GuiPipeline.TEXTURED, // Provide the render layer function
                image,                // The texture Identifier
                this.getX() + 3,      // Destination X
                this.getY() + 3,      // Destination Y
                0,                    // U-coordinate (texture's X offset)
                0,                    // V-coordinate (texture's Y offset)
                this.width - 6,       // Draw width
                this.height - 6,      // Draw height
                this.width - 6,       // Texture width
                this.height - 6       // Texture height
        );
    }
}

