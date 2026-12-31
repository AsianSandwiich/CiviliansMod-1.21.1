package net.asian.civiliansmod.gui.widgets;

import java.util.List;

import net.minecraft.client.input.MouseButtonEvent;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import java.util.ArrayList;

public class GlobalChatScrollWidget extends ContainerObjectSelectionList<ChatReasonEntryScrollContainer> {
    NPCEntity npc;
    CustomChatScreen screen;

    public GlobalChatScrollWidget(NPCEntity npc, Minecraft minecraftClient, int width, int height, int x, int y, int itemHeight, CustomChatScreen screen) {
        super(minecraftClient, width, height, y, itemHeight);
        this.npc = npc;
        this.screen = screen;

        this.setPosition(x, y);
        refreshChildren();
    }

    public void refreshChildren() {
        var entries = new ArrayList<ChatReasonEntryScrollContainer>();
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        var dialogues = npc.getChatManager().getTranslatedDialogues(language);
        var legacy = npc.getChatManager().getCustomDialogues();
        for (NpcChat.ChatReason reason : NpcChat.ChatReason.values()) {
            entries.add(new ChatReasonEntryScrollContainer(npc, reason, dialogues.getOrDefault(reason, List.of()),
                    legacy.getOrDefault(reason, List.of()), screen));
        }
        replaceEntries(entries);
    }

    @Override
    public int getRowLeft() {
        return this.getX();
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor context) {
        this.enableScissor(context);
        this.extractListItems(context);
        context.disableScissor();
        extractScrollbar(context);
    }

    protected void extractScrollbar(GuiGraphicsExtractor context) {
        if (this.visible && maxScrollAmount() > 0) {
            int contentHeight = getTotalContentHeight();
            int visibleHeight = this.height;

            int scrollbarHeight = (int) ((float) visibleHeight * visibleHeight / (float) contentHeight);
            scrollbarHeight = Math.clamp(scrollbarHeight, 32, visibleHeight - 8);

            int scrollY = (int) (this.scrollAmount() * (visibleHeight - scrollbarHeight) / (float) maxScrollAmount()) + this.getY();
            scrollY = Math.max(scrollY, this.getY());

            int scrollbarX = this.scrollBarX();
            // No need for blend states in modern versions as DrawContext handles it
            context.fill(scrollbarX, scrollY - 2, scrollbarX + 3, scrollY + scrollbarHeight, 0xFFAAAAAA);
        }
    }

    protected int getEntryTop(int index) {
        int y = this.getY() - (int) this.scrollAmount();
        for (int i = 0; i < index; i++) {
            y += this.children().get(i).getHeight();
        }
        return y;
    }

    protected int getTotalContentHeight() {
        return this.children().stream().mapToInt(ChatReasonEntryScrollContainer::getHeight).sum();
    }

    @Override
    protected void extractListItems(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        int rowLeft = this.getRowLeft();
        int entryCount = this.getItemCount();

        int y = this.getY() - (int) this.scrollAmount();
        for (int i = 0; i < entryCount; i++) {
            ChatReasonEntryScrollContainer entry = this.children().get(i);
            int entryHeight = entry.getHeight();

            if (y + entryHeight >= this.getY() && y <= this.getBottom()) {
                entry.setX(rowLeft);
                entry.setY(y);
                entry.extractContent(context, entry.isMouseOver(context.mouseX(), context.mouseY()));
            }

            y += entryHeight;
        }
    }

    @Override
    public boolean mouseScrolled(double d, double e, double f, double g) {
        if (!this.visible) {
            return false;
        } else {
            this.setScrollAmount(this.scrollAmount() - g * this.scrollRate());
            return true;
        }
    }

    @Override
    public int maxScrollAmount() {
        return Math.max(0, getTotalContentHeight() - this.getHeight());
    }

    @Override
    protected int scrollBarX() {
        return this.getX() + this.width - 3;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (!this.isMouseOver(mouseX, mouseY)) return false;

        int y = getY() - (int) scrollAmount();
        for (ChatReasonEntryScrollContainer container : children()) {
            if (mouseY >= y && mouseY < y + container.getHeight()) {
                boolean handled = container.mouseClicked(event, doubleClick);
                refreshScrollAmount();
                return handled;
            }
            y += container.getHeight();
        }

        return false;
    }
}
