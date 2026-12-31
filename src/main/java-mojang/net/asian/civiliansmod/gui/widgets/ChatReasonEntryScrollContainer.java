package net.asian.civiliansmod.gui.widgets;

import net.minecraft.client.input.MouseButtonEvent;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import java.util.ArrayList;
import java.util.List;

public class ChatReasonEntryScrollContainer extends ContainerObjectSelectionList.Entry<ChatReasonEntryScrollContainer> {
    List<DialogueRowEntry> entries = new ArrayList<>();
    boolean open = true;
    NpcChat.ChatReason chatReason;

    OpenWidget openWidget;

    public ChatReasonEntryScrollContainer(NPCEntity npc, NpcChat.ChatReason chatReason,
                                          List<String> strings, List<String> legacy, CustomChatScreen screen) {
        this.chatReason = chatReason;
        List<AbstractDialogueEntry> items = new ArrayList<>();
        addDialogueEntries(items, npc, chatReason, strings, screen, false);
        addDialogueEntries(items, npc, chatReason, legacy, screen, true);
        items.add(new AddDialogueEntry(npc, 0, 0, 112, 12, chatReason, screen, false));
        for (int i = 0; i < items.size(); i += 2) {
            entries.add(new DialogueRowEntry(items.subList(i, Math.min(i + 2, items.size()))));
        }

        openWidget = new OpenWidget(0, 0, 10, 10, this, button -> open = !open);
    }

    private static void addDialogueEntries(List<AbstractDialogueEntry> items, NPCEntity npc, NpcChat.ChatReason reason,
                                           List<String> lines, CustomChatScreen screen, boolean legacyCustom) {
        for (int i = 0; i < lines.size(); i++) {
            items.add(new DialogueEntry(npc, screen, reason, lines.get(i), i, legacyCustom));
        }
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

        Minecraft client = Minecraft.getInstance();

        //background first
        context.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("widget/button"), x, y, 145, 13, ARGB.colorFromFloat(1.0f, 0.5f, 0.5f, 1.0f));

        //arrow
        openWidget.setX(x + 1);
        openWidget.setY(y);
        openWidget.extractRenderState(context);

        //dialogue up also with Pipelines
        context.text(client.font, String.valueOf(chatReason.getName()), x + 15, y + 3, 0xFFFFFFFF);

        //entrys
        if (open) {
            int i = 15;
            for (DialogueRowEntry entry : entries) {
                entry.setX(x);
                entry.setY(y + i);
                entry.extractContent(context, hovered);
                i += 15;
            }
        }
    }

    public int getHeight() {
        return 15 + (open ? (entries.size() * 15) : 0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        //click on arrow
        if (openWidget.isMouseOver(mouseX, mouseY)) {
            openWidget.mouseClicked(event, doubleClick);
            return true;
        }

        if (!open || entries.isEmpty()) return false;

        for (DialogueRowEntry row : entries) {
            if (row.mouseClicked(event, doubleClick)) {
                return true;
            }

        }
        return false;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    public boolean getOpen() {
        return open;
    }
}
