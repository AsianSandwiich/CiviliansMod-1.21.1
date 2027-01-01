package net.asian.civiliansmod.gui.widgets;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.asian.civiliansmod.gui.EditDialogueScreen;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload.Selection;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;

public class DialogueEntry extends AbstractDialogueEntry {
    private final CustomChatScreen screen;
    private final Selection selection;

    protected DialogueEntry(NPCEntity npc, CustomChatScreen screen, NpcChat.ChatReason reason,
                            String dialogue, int index, boolean legacyCustom) {
        super(0, 0, 112, 12, reason, button ->
                MinecraftClient.getInstance().setScreen(new EditDialogueScreen(npc, dialogue, reason, index, screen, legacyCustom)));
        this.screen = screen;
        this.selection = new Selection(reason, legacyCustom, index, dialogue);
    }

    private int checkboxX() {
        return getX() + getWidth() - 12;
    }

    @Override
    public void render(DrawContext context, int x, int y, int mouseX, int mouseY, boolean hovered, float delta) {
        super.render(context, x, y, mouseX, mouseY, hovered, delta);
        var font = MinecraftClient.getInstance().textRenderer;
        int availableWidth = getWidth() - 19;
        String text = selection.text();
        if (font.getWidth(text) > availableWidth) {
            text = font.trimToWidth(text, availableWidth - font.getWidth("...")) + "...";
        }
        context.drawTextWithShadow(font, text, getX() + 4, getY() + 2, 0xFFFFFFFF);

        int boxX = checkboxX();
        int boxY = getY() + 2;
        boolean selected = screen.isSelected(selection);
        context.fill(boxX, boxY, boxX + 8, boxY + 8, selected ? 0xFF508B50 : 0xFF333333);
        context.drawStrokedRectangle(boxX, boxY, 8, 8, isMouseOver(mouseX, mouseY) ? 0xFFFFFFFF : 0xFFAAAAAA);
        if (selected) {
            context.fill(boxX + 2, boxY + 4, boxX + 3, boxY + 5, 0xFFFFFFFF);
            context.fill(boxX + 3, boxY + 5, boxX + 4, boxY + 6, 0xFFFFFFFF);
            context.fill(boxX + 4, boxY + 4, boxX + 5, boxY + 5, 0xFFFFFFFF);
            context.fill(boxX + 5, boxY + 3, boxX + 6, boxY + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button != 0 || !isMouseOver(mouseX, mouseY)) return false;
        if (mouseX >= checkboxX() - 2) {
            screen.toggleSelection(selection);
            return true;
        }
        return super.mouseClicked(click, doubleClick);
    }
}
