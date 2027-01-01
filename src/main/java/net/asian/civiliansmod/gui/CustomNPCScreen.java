package net.asian.civiliansmod.gui;

import net.minecraft.text.Text;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.DrawContext;
import net.asian.civiliansmod.custom_skins.SkinFolderManager;
import net.asian.civiliansmod.CiviliansMod;
import net.asian.civiliansmod.chat.NpcChat;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.gui.widgets.ImageButtonWidget;
import net.asian.civiliansmod.util.NPCUtil;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.minecraft.util.Identifier;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Class to display custom models choose by the player
 */
public class CustomNPCScreen extends AbstractNPCScreen {
    private static final int PANEL_WIDTH = 120;
    private static final int PANEL_GAP = 8;
    private static final int SIDE_LAYOUT_WIDTH = 256 + PANEL_GAP + PANEL_WIDTH + 12;

    public CustomNPCScreen(NPCEntity npc) {
        super(npc);
    }

    public CustomNPCScreen(NPCEntity npc, int selected, int defaultSkin, int selectedVariantIndex, boolean follow, boolean stay) {
        super(npc, selected, defaultSkin, selectedVariantIndex, follow, stay);
    }

    @Override
    protected List<Integer> getSkinsToRender() {
        return IntStream.range(0, NPCUtil.getSkins().size())
                .filter(i -> {
                    SkinIdentifier skin = NPCUtil.getSkins().get(i);
                    return skin.custom();
                })
                .boxed()
                .sorted(Comparator.comparingInt(value -> {
                    SkinIdentifier skin = NPCUtil.getSkins().get(value);
                    return skin.slim() ? 1 : 0;
                }))
                .toList();
    }

    /**
     * We add the reset button to collect skins.
     * Texture from <a href="https://github.com/McMellonTeam/easierworldcreator">EWC mod</a>
     */
    @Override
    protected void init() {
        super.init();
        int containerHeight = 166;
        int containerX = customizerLeft();
        int containerY = (this.height - containerHeight) / 2;

        addUploadButtons();
        this.addDrawableChild(new ImageButtonWidget(
                containerX + 235, containerY + containerHeight - 160, 15, 15,
                Identifier.of(CiviliansMod.MOD_ID, "textures/gui/reset_button.png"),
                (press) -> {
                    NPCUtil.refreshTextures();
                    NpcChat.refresh();
                    this.toRender = getSkinsToRender();
                    this.clearAndInit();
                }
        ));
    }

    @Override
    protected int customizerLeft() {
        return usesSidePanel() ? (width - 256 - PANEL_GAP - PANEL_WIDTH) / 2 : super.customizerLeft();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        boolean sidePanel = usesSidePanel();
        int x = uploadPanelX();
        int y = uploadPanelY();
        int right = x + (sidePanel ? PANEL_WIDTH : 228);
        int bottom = y + (sidePanel ? 75 : 28);

        // Match the bevel and colors of the main customizer texture.
        context.fill(x, y, right, bottom, 0xFF000000);
        context.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFFC6C6C6);
        context.fill(x + 1, y + 1, right - 1, y + 3, 0xFFFFFFFF);
        context.fill(x + 1, y + 1, x + 3, bottom - 1, 0xFFFFFFFF);
        context.fill(x + 2, bottom - 3, right - 1, bottom - 1, 0xFF555555);
        context.fill(right - 3, y + 2, right - 1, bottom - 1, 0xFF555555);
        context.drawCenteredTextWithShadow(textRenderer, Text.translatable("civilians.gui.upload_custom_skin"),
                x + (sidePanel ? PANEL_WIDTH / 2 : 55), y + (sidePanel ? 9 : 10), 0xFFFFFFFF);
    }

    private void addUploadButtons() {
        boolean sidePanel = usesSidePanel();
        int x = uploadPanelX();
        int y = uploadPanelY();
        addDrawableChild(ButtonWidget.builder(Text.translatable("civilians.gui.wide_skin"),
                button -> SkinFolderManager.openFolder(SkinFolderManager.NPCModel.WIDE))
                .dimensions(x + (sidePanel ? 8 : 110), y + (sidePanel ? 23 : 5), sidePanel ? PANEL_WIDTH - 16 : 54, 18).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("civilians.gui.slim_skin"),
                button -> SkinFolderManager.openFolder(SkinFolderManager.NPCModel.SLIM))
                .dimensions(x + (sidePanel ? 8 : 168), y + (sidePanel ? 47 : 5), sidePanel ? PANEL_WIDTH - 16 : 54, 18).build());
    }

    private boolean usesSidePanel() {
        return width >= SIDE_LAYOUT_WIDTH;
    }

    private int uploadPanelX() {
        return customizerLeft() + (usesSidePanel() ? 256 + PANEL_GAP : 14);
    }

    private int uploadPanelY() {
        int mainTop = (height - 166) / 2;
        return usesSidePanel() ? mainTop + 38 : Math.min(mainTop + 168, height - 28);
    }
}
