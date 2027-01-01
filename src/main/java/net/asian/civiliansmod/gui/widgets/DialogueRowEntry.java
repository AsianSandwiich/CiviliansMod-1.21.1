package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.widget.ElementListWidget;
import java.util.List;

public class DialogueRowEntry extends ElementListWidget.Entry<DialogueRowEntry> {
    private final List<AbstractDialogueEntry> dialogueEntryList;

    public DialogueRowEntry(List<AbstractDialogueEntry> entries) {
        dialogueEntryList = List.copyOf(entries);
    }

    @Override
    public List<? extends Selectable> selectableChildren() {
        return List.of();
    }

    @Override
    public List<? extends Element> children() {
        return List.of();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
        int x = getX();
        int y = getY();

        int offsetX = 0;

        for (AbstractDialogueEntry entry : dialogueEntryList) {
            int entryX = x + offsetX;
            int entryY = y;

            entry.setX(entryX);
            entry.setY(entryY);

            entry.render(context, entryX, entryY, mouseX, mouseY, entry.isMouseOver(mouseX, mouseY), tickDelta);
            offsetX += 117;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        for (AbstractDialogueEntry entry : dialogueEntryList) {
            if (entry.mouseClicked(click, doubleClick)) {
                return true;
            }
        }
        return false;
    }
}
