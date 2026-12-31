package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import java.util.List;

public class DialogueRowEntry extends ContainerObjectSelectionList.Entry<DialogueRowEntry> {
    private final List<AbstractDialogueEntry> dialogueEntryList;

    public DialogueRowEntry(List<AbstractDialogueEntry> entries) {
        dialogueEntryList = List.copyOf(entries);
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return List.of();
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return List.of();
    }

    @Override
    public void extractContent(GuiGraphicsExtractor context, boolean hovered) {
        int x = getX();
        int y = getY();

        int offsetX = 0;

        for (AbstractDialogueEntry entry : dialogueEntryList) {
            int entryX = x + offsetX;
            int entryY = y;

            entry.setX(entryX);
            entry.setY(entryY);

            entry.extractRenderState(context);
            offsetX += 117;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (AbstractDialogueEntry entry : dialogueEntryList) {
            if (entry.mouseClicked(event, doubleClick)) {
                return true;
            }
        }
        return false;
    }
}
