package net.asian.civiliansmod.gui;

import java.util.Set;
import java.util.LinkedHashSet;
import net.minecraft.client.font.MultilineText;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload.Selection;
import net.asian.civiliansmod.networking.payload.npc.dialogue.DeleteSelectedDialoguesPayload;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.widgets.GlobalChatScrollWidget;
import net.asian.civiliansmod.gui.widgets.TextButtonWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;

public class CustomChatScreen extends AbstractConfigScreen {
    private final GlobalChatScrollWidget chatScrollWidget;
    private final Set<Selection> selected = new LinkedHashSet<>();
    private TextButtonWidget deleteButton;

    public CustomChatScreen(NPCEntity npc) {
        super(npc, Text.translatable("civilians.gui.chat_title"));
        chatScrollWidget = new GlobalChatScrollWidget(npc, MinecraftClient.getInstance(), 236, 134, 0, 0, 10, this);
    }

    @Override
    public void init() {
        super.init();
        int x = width / 2;
        int y = height / 2;

        chatScrollWidget.setX(x - 114);
        chatScrollWidget.setY(y - 60);
        chatScrollWidget.refreshChildren();
        this.addDrawableChild(chatScrollWidget);

        deleteButton = new TextButtonWidget(x - 64, y + 87, 128, 15,
                Text.empty(), button -> confirmDeletion());
        addDrawableChild(deleteButton);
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
        deleteButton.visible = hasSelection;
        deleteButton.active = hasSelection && ClientPlayNetworking.canSend(DeleteSelectedDialoguesPayload.ID);
        deleteButton.setMessage(selected.isEmpty()
                ? Text.translatable("civilians.gui.delete_selected")
                : Text.translatable("civilians.gui.delete_selected_count", selected.size()));
    }

    private void confirmDeletion() {
        List<Selection> batch = List.copyOf(selected);
        MinecraftClient client = MinecraftClient.getInstance();
        String language = client.getLanguageManager().getLanguage();
        client.setScreen(new ConfirmScreen(this, button -> {
            if (ClientPlayNetworking.canSend(DeleteSelectedDialoguesPayload.ID)) {
                ClientPlayNetworking.send(new DeleteSelectedDialoguesPayload(npc.getUuid(), language, batch));
            }
            selected.clear();
            client.setScreen(this);
        }, button -> client.setScreen(this), MultilineText.create(textRenderer,
                Text.translatable("civilians.gui.confirm_delete_selected", batch.size())), 0xFFFFFFFF));
    }

    public boolean isForNpc(int entityId) {
        return npc.getId() == entityId;
    }

    public void fullInit() {
        selected.clear();
        updateDeleteButton();
        List<Boolean> openList = new ArrayList<>();
        double offsetY = chatScrollWidget.getScrollY();
        chatScrollWidget.children().forEach(chatReasonEntryScrollContainer -> {
            openList.add(chatReasonEntryScrollContainer.getOpen());
        });

        chatScrollWidget.refreshChildren();
        chatScrollWidget.setScrollY(Math.min(offsetY, chatScrollWidget.getMaxScrollY()));
        chatScrollWidget.refreshScroll();

        for (int i = 0; i < chatScrollWidget.children().size() && i < openList.size(); i++) {
            chatScrollWidget.children().get(i).setOpen(openList.get(i));
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        int x = width / 2;
        int y = height / 2;
        Identifier guiTexture = Identifier.of("civiliansmod", "textures/gui/chat_gui.png");
        context.drawTexture(RenderPipelines.GUI_TEXTURED, guiTexture, x - 128, y - 83, 0, 0, 256, 166, 256, 166);
    }
}
