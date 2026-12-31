package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.input.MouseButtonEvent;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.AddDialogueScreen;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

public class AddDialogueEntry extends AbstractDialogueEntry {
    Identifier TEXTURE = Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "textures/gui/add_button.png");
    boolean customMode;

    protected AddDialogueEntry(NPCEntity npc, int x, int y, int width, int height, NpcChat.ChatReason chatReason, CustomChatScreen screen, boolean customMode) {
        super(x, y, width, height, chatReason, button -> {
            Minecraft.getInstance().gui.setScreen(new AddDialogueScreen(npc, "", chatReason, screen, customMode));
        });
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        int x = getX();
        int y = getY();
        super.extractContents(context);
        context.blit(GuiPipeline.TEXTURED, TEXTURE, x + width / 2 - 4, y + 2, 0, 0, 8, 8, 8, 8);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.isLeftMouse() && this.isMouseOver(mouseX, mouseY)) {
            this.onPress.onPress(this);
            return true;
        }
        return false;
    }
}