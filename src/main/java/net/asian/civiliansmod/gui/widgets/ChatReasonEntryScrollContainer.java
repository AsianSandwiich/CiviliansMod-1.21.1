package net.asian.civiliansmod.gui.widgets;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;

public class ChatReasonEntryScrollContainer extends ElementListWidget.Entry<ChatReasonEntryScrollContainer> {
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
    public List<? extends Selectable> selectableChildren() {
        return List.of();
    }

    @Override
    public List<? extends Element> children() {
        return List.of();
    }

    @Override
    public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickDelta) {

        MinecraftClient client = MinecraftClient.getInstance();

        //background first
        context.setShaderColor(0.5F, 0.5F, 1.0F, 1.0F);
        context.drawNineSlicedTexture(net.minecraft.client.gui.widget.ClickableWidget.WIDGETS_TEXTURE,
                x, y, 145, 13, 4, 20, 200, 20, 0, 66);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        //arrow
        openWidget.setX(x + 1);
        openWidget.setY(y);
        openWidget.render(context, mouseX, mouseY, tickDelta);

        //dialogue up also with Pipelines
        context.drawTextWithShadow(client.textRenderer, String.valueOf(chatReason.getName()), x + 15, y + 3, 0xFFFFFFFF);

        //entrys
        if (open) {
            int i = 15;
            for (DialogueRowEntry entry : entries) {
                entry.render(context, index, y + i, x, 110, 12, mouseX, mouseY, hovered, tickDelta);
                i += 15;
            }
        }
    }

    public int getHeight() {
        return 15 + (open ? (entries.size() * 15) : 0);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        if (openWidget.isMouseOver(mouseX, mouseY)) return openWidget.mouseClicked(mouseX, mouseY, button);
        if (!open) return false;
        for (DialogueRowEntry row : entries) {
            if (row.mouseClicked(mouseX, mouseY, button)) return true;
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
