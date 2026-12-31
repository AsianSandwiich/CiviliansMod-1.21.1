package net.asian.civiliansmod.gui;

import java.util.Set;

import java.util.LinkedHashSet;

import net.minecraft.client.gui.components.MultiLineLabel;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload.Selection;

import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload;

import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.widgets.GlobalChatScrollWidget;
import net.asian.civiliansmod.gui.widgets.TextButtonWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;

public class CustomChatScreen extends AbstractConfigScreen {
    private final GlobalChatScrollWidget chatScrollWidget;
    private final Set<Selection> selected = new LinkedHashSet<>();
    private TextButtonWidget deleteButton;

    public CustomChatScreen(NPCEntity npc) {
        super(npc, Component.translatable("civilians.gui.chat_title"));
        chatScrollWidget = new GlobalChatScrollWidget(npc, Minecraft.getInstance(), 236, 134, 0, 0, 10, this);
    }

    @Override
    public void init() {
        super.init();
        int x = width / 2;
        int y = height / 2;

        chatScrollWidget.setX(x - 114);
        chatScrollWidget.setY(y - 60);
        chatScrollWidget.refreshChildren();
        this.addRenderableWidget(chatScrollWidget);

        deleteButton = new TextButtonWidget(x - 64, y + 87, 128, 15,
                Component.empty(), button -> confirmDeletion());
        addRenderableWidget(deleteButton);
        updateDeleteButton();
    }

    public boolean isSelected(Selection selection) {
        return selected.contains(selection);
    }

    public void toggleSelection(Selection selection) {
        if (!selected.remove(selection) && selected.size() < DeleteSelectedDialoguesPayload.MAX_SELECTIONS) {
            selected.add(selection);
        }
        updateDeleteButton();
    }

    private void updateDeleteButton() {
        if (deleteButton == null) return;
        boolean hasSelection = !selected.isEmpty();
        deleteButton.setVisible(hasSelection);
        deleteButton.active = hasSelection && ClientPlayNetworking.canSend(DeleteSelectedDialoguesPayload.ID);
        deleteButton.setMessage(selected.isEmpty()
                ? Component.translatable("civilians.gui.delete_selected")
                : Component.translatable("civilians.gui.delete_selected_count", selected.size()));
    }

    private void confirmDeletion() {
        List<Selection> batch = List.copyOf(selected);
        Minecraft client = Minecraft.getInstance();
        String language = client.getLanguageManager().getSelected();
        client.gui.setScreen(new ConfirmScreen(this, button -> {
            if (ClientPlayNetworking.canSend(DeleteSelectedDialoguesPayload.ID)) {
                ClientPlayNetworking.send(new DeleteSelectedDialoguesPayload(npc.getUUID(), language, batch));
            }
            selected.clear();
            client.gui.setScreen(this);
        }, button -> client.gui.setScreen(this), MultiLineLabel.create(font,
                Component.translatable("civilians.gui.confirm_delete_selected", batch.size())), 0xFFFFFFFF));
    }

    public boolean isForNpc(int entityId) {
        return npc.getId() == entityId;
    }

    public void fullInit() {
        selected.clear();
        updateDeleteButton();
        List<Boolean> openList = new ArrayList<>();
        double offsetY = chatScrollWidget.scrollAmount();
        chatScrollWidget.children().forEach(chatReasonEntryScrollContainer -> {
            openList.add(chatReasonEntryScrollContainer.getOpen());
        });

        chatScrollWidget.refreshChildren();
        chatScrollWidget.setScrollAmount(Math.min(offsetY, chatScrollWidget.maxScrollAmount()));
        chatScrollWidget.refreshScrollAmount();

        for (int i = 0; i < chatScrollWidget.children().size() && i < openList.size(); i++) {
            chatScrollWidget.children().get(i).setOpen(openList.get(i));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        super.extractBackground(context);
        int x = width / 2;
        int y = height / 2;
        Identifier guiTexture = Identifier.fromNamespaceAndPath("civiliansmod", "textures/gui/chat_gui.png");
        context.blit(GuiPipeline.TEXTURED, guiTexture, x - 128, y - 83, 0, 0, 256, 166, 256, 166);
    }
}
