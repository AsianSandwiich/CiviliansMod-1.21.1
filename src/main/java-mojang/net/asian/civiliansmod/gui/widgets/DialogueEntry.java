package net.asian.civiliansmod.gui.widgets;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.asian.civiliansmod.gui.EditDialogueScreen;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload.Selection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class DialogueEntry extends AbstractDialogueEntry {
    private final CustomChatScreen screen;
    private final Selection selection;

    protected DialogueEntry(NPCEntity npc, CustomChatScreen screen, NpcChat.ChatReason reason,
                            String dialogue, int index, boolean legacyCustom) {
        super(0, 0, 112, 12, reason, button ->
                Minecraft.getInstance().gui.setScreen(new EditDialogueScreen(npc, dialogue, reason, index, screen, legacyCustom)));
        this.screen = screen;
        this.selection = new Selection(reason, legacyCustom, index, dialogue);
    }

    private int checkboxX() {
        return getX() + getWidth() - 12;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
        super.extractContents(context);
        var font = Minecraft.getInstance().font;
        int availableWidth = getWidth() - 19;
        String text = selection.text();
        if (font.width(text) > availableWidth) {
            text = font.plainSubstrByWidth(text, availableWidth - font.width("...")) + "...";
        }
        context.text(font, text, getX() + 4, getY() + 2, 0xFFFFFFFF);

        int x = checkboxX();
        int y = getY() + 2;
        boolean selected = screen.isSelected(selection);
        context.fill(x, y, x + 8, y + 8, selected ? 0xFF508B50 : 0xFF333333);
        context.outline(x, y, 8, 8, isMouseOver(context.mouseX(), context.mouseY()) ? 0xFFFFFFFF : 0xFFAAAAAA);
        if (selected) {
            context.fill(x + 2, y + 4, x + 3, y + 5, 0xFFFFFFFF);
            context.fill(x + 3, y + 5, x + 4, y + 6, 0xFFFFFFFF);
            context.fill(x + 4, y + 4, x + 5, y + 5, 0xFFFFFFFF);
            context.fill(x + 5, y + 3, x + 6, y + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!event.isLeftMouse() || !isMouseOver(event.x(), event.y())) return false;
        if (event.x() >= checkboxX() - 2) {
            if (!doubleClick) screen.toggleSelection(selection);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
