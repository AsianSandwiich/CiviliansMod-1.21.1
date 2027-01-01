package net.asian.civiliansmod.gui.widgets;

import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.CustomChatScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.util.math.MathHelper;
import java.util.ArrayList;
import java.util.List;

public class GlobalChatScrollWidget extends ElementListWidget<ChatReasonEntryScrollContainer> {
    NPCEntity npc;
    CustomChatScreen screen;

    public GlobalChatScrollWidget(NPCEntity npc, MinecraftClient minecraftClient, int width, int height, int x, int y, int itemHeight, CustomChatScreen screen) {
        super(minecraftClient, width, height, y, y + height, itemHeight);
        this.npc = npc;
        this.screen = screen;

        this.setLeftPos(x);
        refreshChildren();
    }

    public void setBounds(int x, int y) {
        updateSize(width, height, y, y + height);
        setLeftPos(x);
    }

    public void refreshChildren() {
        var entries = new ArrayList<ChatReasonEntryScrollContainer>();
        String language = MinecraftClient.getInstance().getLanguageManager().getLanguage();
        var dialogues = npc.getChatManager().getTranslatedDialogues(language);
        var legacy = npc.getChatManager().getCustomDialogues();
        for (NpcChat.ChatReason reason : NpcChat.ChatReason.values()) {
            entries.add(new ChatReasonEntryScrollContainer(npc, reason, dialogues.getOrDefault(reason, List.of()),
                    legacy.getOrDefault(reason, List.of()), screen));
        }
        clearEntries();
        entries.forEach(this::addEntry);
    }

    @Override
    public int getRowLeft() {
        return this.left;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.enableScissor(context);
        this.renderList(context, mouseX, mouseY, delta);
        context.disableScissor();
        renderScrollBar(context);
    }

    protected void renderScrollBar(DrawContext context) {
        if (getMaxScroll() > 0) {
            int contentHeight = getMaxPosition();
            int visibleHeight = this.height;

            int scrollbarHeight = (int) ((float) visibleHeight * visibleHeight / (float) contentHeight);
            scrollbarHeight = MathHelper.clamp(scrollbarHeight, 32, visibleHeight - 8);

            int scrollY = (int) (this.getScrollAmount() * (visibleHeight - scrollbarHeight) / (float) getMaxScroll()) + this.top;
            scrollY = Math.max(scrollY, this.top);

            int scrollbarX = this.getScrollbarPositionX();
            // No need for blend states in modern versions as DrawContext handles it
            context.fill(scrollbarX, scrollY - 2, scrollbarX + 3, scrollY + scrollbarHeight, 0xFFAAAAAA);
        }
    }


    @Override
    protected int getRowTop(int index) {
        int y = this.top - (int) this.getScrollAmount();
        for (int i = 0; i < index; i++) {
            y += this.children().get(i).getHeight();
        }
        return y;
    }

    @Override
    protected int getMaxPosition() {
        return this.children().stream().mapToInt(ChatReasonEntryScrollContainer::getHeight).sum();
    }

    protected void renderList(DrawContext context, int mouseX, int mouseY, float delta) {
        int rowLeft = this.getRowLeft();
        int rowWidth = this.getRowWidth();
        int entryCount = this.getEntryCount();

        int y = this.top - (int) this.getScrollAmount();
        for (int i = 0; i < entryCount; i++) {
            ChatReasonEntryScrollContainer entry = this.children().get(i);
            int entryHeight = entry.getHeight();

            if (y + entryHeight >= this.top && y <= this.bottom) {
                this.renderEntry(context, mouseX, mouseY, delta, i, rowLeft, y, rowWidth, entryHeight);
            }

            y += entryHeight;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!isMouseOver(mouseX, mouseY)) return false;
        setScrollAmount(getScrollAmount() - amount * 15.0);
        return true;
    }

    @Override
    public int getMaxScroll() {
        return Math.max(0, getMaxPosition() - (this.bottom - this.top));
    }

    @Override
    protected int getScrollbarPositionX() {
        return this.left + this.width - 3;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.isMouseOver(mouseX, mouseY)) return false;
        if (mouseX >= getScrollbarPositionX()) {
            updateScrollingState(mouseX, mouseY, button);
            return button == 0 && getMaxScroll() > 0;
        }

        int y = top - (int) getScrollAmount();
        for (ChatReasonEntryScrollContainer container : children()) {
            if (mouseY >= y && mouseY < y + container.getHeight()) {
                boolean handled = container.mouseClicked(mouseX, mouseY, button);
                setScrollAmount(getScrollAmount());
                return handled;
            }
            y += container.getHeight();
        }

        return false;
    }
}
