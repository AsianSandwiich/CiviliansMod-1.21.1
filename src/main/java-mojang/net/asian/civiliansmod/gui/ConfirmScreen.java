package net.asian.civiliansmod.gui;

import net.minecraft.client.Minecraft;

import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.gui.widgets.TextButtonWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ConfirmScreen extends Screen {
    Screen parent;
    Button.OnPress confirmAction;
    Button.OnPress cancelAction;
    MultiLineLabel text;
    int color;

    public ConfirmScreen(Screen parent, Button.OnPress confirmAction, Button.OnPress cancelAction, MultiLineLabel text, int color) {
        super(Component.literal("confirm"));
        this.parent = parent;
        this.confirmAction = confirmAction;
        this.cancelAction = cancelAction;
        this.text = text;
        this.color = color;
    }

    @Override
    protected void init() {
        int x = width / 2;
        int y = height / 2;
        super.init();
        TextButtonWidget confirm = new TextButtonWidget(x + 6, y + 30, 60, 15, Component.translatable("civilians.gui.confirm"), confirmAction, 0xFFFFFFFF, 0xFF00FF00);
        TextButtonWidget cancel = new TextButtonWidget(x - 66, y + 30, 60, 15, Component.translatable("civilians.gui.cancel"), cancelAction, 0xFFFFFFFF, 0xFFFF0000);

        addRenderableWidget(confirm);
        addRenderableWidget(cancel);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        int x = width / 2;
        int y = height / 2;
        text.visitLines(net.minecraft.client.gui.TextAlignment.CENTER, x, y - 6, 9, context.textRenderer());
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        int x = width / 2;
        int y = height / 2;
        super.extractBackground(context);
        context.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/edit_dialogue_screen.png"), x - 150, y - 35, 0, 0, 300, 70, 300, 70);
    }
}
