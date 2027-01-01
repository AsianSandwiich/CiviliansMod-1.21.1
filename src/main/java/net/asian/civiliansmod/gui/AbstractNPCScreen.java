package net.asian.civiliansmod.gui;

import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.util.SkinIdentifier;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeBaseSkinPayload;
import net.asian.civiliansmod.networking.payload.npc.skin.ChangeSkinPayload;
import net.asian.civiliansmod.networking.NPCDataPayload;
import net.asian.civiliansmod.util.NPCUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

public abstract class AbstractNPCScreen extends AbstractConfigScreen {
    private final NPCEntity npc;
    private SliderWidget wanderSlider;
    private boolean battleBuddy;
    private int wanderRadius;

    // Layout constants
    private static final int ENTITY_PREVIEW_SIZE = 25; // Downscaled preview
    private static final int ENTITY_SPACING = 58;     // Adjusted spacing
    private static final int COLUMN_WIDTH = 130;
    private final int defaultSkin;
    private int selectedVariant; // No variant is selected by default
    private int selectedVariantIndex = -1; // No variant is selected by default
    private int scrollOffset = 0;  // Current scroll offset
    private int maxScrollOffset;  // Maximum allowed scroll offset
    private boolean isScrolling = false; // True if currently dragging the scrollbar
    private int scrollbarHeight = 0;
    private int scrollbarY = 0;
    private final int originalVariant;
    private int scrollbarGrabOffset = 0;
    private TextFieldWidget nameInputField;
    private ButtonWidget battleBuddyButton;
    private float smoothHeadYaw = 0.0F;
    private float smoothPitch = 0.0F;
    private NPCEntity previewCenter;

    /**
     * used to know if the variant should be saved.
     */
    boolean save = false;

    boolean follow;
    boolean stay;

    int startVariantIndex = 0;

    List<Integer> toRender = new ArrayList<>();


    public AbstractNPCScreen(NPCEntity npc) {
        this(npc, -1, NPCUtil.getSkins().indexOf(npc.getSkinManager().getIdSkin()));
    }

    public AbstractNPCScreen(NPCEntity npc, int selected, int defaultSkin) {
        super(npc, Text.literal("Change NPC Variant"));
        this.npc = npc;
        this.selectedVariant = selected;
        toRender = getSkinsToRender();
        this.originalVariant = NPCUtil.getSkins().indexOf(npc.getSkinManager().getIdSkin()); // Save the current variant to initialize the preview
        this.defaultSkin = defaultSkin;
        this.follow = npc.isFollowing();
        this.stay = npc.isPaused();
        this.battleBuddy = npc.isBattleBuddy();
        this.wanderRadius = Math.round(npc.getWanderRadius());
    }

    protected abstract List<Integer> getSkinsToRender();


    @Override
    public boolean shouldPause() {
        return false;
    }

    private void updateScrollBarDimensions() {
        // Container dimensions
        int containerHeight = 166;
        int containerY = (this.height - containerHeight) / 2;

        // Total rows and visible rows calculation
        int totalRows = (int) Math.ceil(((double) (toRender.size()) / 3)); // Total number of rows
        int visibleRows = (containerHeight - 55) / ENTITY_SPACING; // Adjust relative to the container height


        this.maxScrollOffset = Math.max(0, (totalRows - visibleRows) * ENTITY_SPACING);

        startVariantIndex = scrollOffset / ENTITY_SPACING * 3;

        // Scroll bar total height based on the container
        int scrollBarTotalHeight = containerHeight - 55; // Leave padding inside the container


        this.scrollbarHeight = 15;
        this.scrollbarY = containerY + 40 + (int) ((float) this.scrollOffset / this.maxScrollOffset * (scrollBarTotalHeight - this.scrollbarHeight));
    }

    protected int customizerLeft() {
        return (width - 256) / 2;
    }

    @Override
    protected int panelCenterX() {
        return customizerLeft() + 128;
    }

    private void drawMainContainer(DrawContext context) {
        // Texture Identifier moved here
        Identifier guiTexture = Identifier.of("civiliansmod", "textures/gui/gui.png");

        // Define the container size (ensure it matches the dimensions of 'gui.png')
        int containerWidth = 256; // Width of 'gui.png'
        int containerHeight = 166; // Height of 'gui.png'

        // Calculate the position to center the container on the screen
        int containerX = customizerLeft();
        int containerY = (this.height - containerHeight) / 2;

        int tintColor = 0xFFFFFFFF;

        // Draw the container texture (centered)
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,   // Specify the render layer function
                guiTexture,             // Texture Identifier
                containerX,             // X position
                containerY,             // Y position
                0.0F,                      // U coordinate of the texture
                0.0F,                      // V coordinate of the texture
                containerWidth,         // Width of the region to draw
                containerHeight,        // Height of the region to draw
                containerWidth,         // Width of the texture
                containerHeight,         // Height of the texture
                tintColor
        );
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Render the custom GUI container (Your GUI background)
        this.drawMainContainer(context);

        // Render the default elements
        super.render(context, mouseX, mouseY, delta);

        // Center text
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Civilian Customizer"), panelCenterX(), 30, 0xFFFFFF);

        // Render center preview and variants
        renderCenterPreview(context, mouseX, mouseY);

        renderVariants(context, mouseX, mouseY);

        // Render the scroll bar
        renderVanillaScrollBar(context);

        // Render the name input field
        this.nameInputField.render(context, mouseX, mouseY, delta);

    }

// Update the init() method - add these buttons after the follow button:

    @Override
    protected void init() {
        super.init();
        int containerWidth = 256;
        int containerHeight = 166;
        int containerX = customizerLeft();
        int containerY = (this.height - containerHeight) / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wide"),
                button -> openSkinTab(new DefaultNPCScreen(this.npc, this.selectedVariant, defaultSkin, selectedVariantIndex, follow, stay))
        ).dimensions(containerX + 82, containerY + 22, 39, 12).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Slim"),
                button -> openSkinTab(new SlimNPCScreen(this.npc, this.selectedVariant, defaultSkin, selectedVariantIndex, follow, stay))
        ).dimensions(containerX + 121, containerY + 22, 40, 12).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Custom"),
                button -> openSkinTab(new CustomNPCScreen(this.npc, this.selectedVariant, defaultSkin, selectedVariantIndex, follow, stay))
        ).dimensions(containerX + 161, containerY + 22, 39, 12).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Save"), button -> {
            save = true;
            this.close();
            scrollOffset = 0;
            updateScrollBarDimensions();
        }).dimensions(containerX + 11, containerY + 136, 50, 14).build());

        String currentName = npc.getCustomName() != null ? npc.getCustomName().getString() : "";
        this.nameInputField = new TextFieldWidget(
                this.textRenderer,
                containerX + 5, containerY + 22, 62, 14, Text.literal("Enter NPC Name")
        );

        // Follow button
        ButtonWidget followButton = ButtonWidget.builder(Text.literal(npc.isFollowing() ? "Follow: On" : "Follow: Off"), button -> {
                    boolean newState = !npc.isFollowing();
                    npc.setFollowing(newState);
                    button.setMessage(Text.literal(newState ? "Follow: On" : "Follow: Off"));

                    updateMovementControls();
                }).dimensions(containerX + 202, containerY + containerHeight - 95, 49, 20)
                .build();
        followButton.active = !npc.isPaused();
        this.addDrawableChild(followButton);

        // Stay button
        ButtonWidget pauseButton = ButtonWidget.builder(Text.literal(npc.isPaused() ? "Stay: On" : "Stay: Off"), button -> {
                    boolean newState = !npc.isPaused();
                    npc.setPaused(newState);
                    followButton.active = !newState;
                    button.setMessage(Text.literal(newState ? "Stay: On" : "Stay: Off"));

                    updateMovementControls();
                }).dimensions(containerX + 202, containerY + containerHeight - 124, 49, 20)
                .build();
        this.addDrawableChild(pauseButton);

        battleBuddyButton = ButtonWidget.builder(
                        Text.literal(npc.isBattleBuddy() ? "Battle: On" : "Battle: Off"),
                        button -> {
                            boolean newState = !npc.isBattleBuddy();
                            npc.setBattleBuddy(newState);
                            updateMovementControls();
                        }).dimensions(containerX + 202, containerY + containerHeight - 66, 49, 20)
                .build();
        this.addDrawableChild(battleBuddyButton);

        // NEW: Wander Scale slider (only visible when Stay and Follow are OFF)
        this.wanderSlider = new SliderWidget(
                containerX + 202, containerY + containerHeight - 37, 49, 20,
                Text.literal("Range: " + this.wanderRadius),
                (this.wanderRadius - 1.0) / 63.0 // Normalize to 0-1
        ) {
            @Override
            protected void updateMessage() {
                this.setMessage(Text.literal("Range: " + Math.round(this.value * 63.0 + 1.0)));
            }

            @Override
            protected void applyValue() {
                wanderRadius = (int) Math.round(this.value * 63.0 + 1.0);
            }
        };

        updateMovementControls();
        this.addDrawableChild(this.wanderSlider);

        this.nameInputField.setText(currentName);
        this.nameInputField.setMaxLength(32);
        this.addSelectableChild(this.nameInputField);

        int totalRows = 22;
        int visibleRows = (this.height - 100) / ENTITY_SPACING;
        this.maxScrollOffset = Math.max(0, (totalRows - visibleRows) * ENTITY_SPACING);
        updateScrollBarDimensions();
    }

    private void updateMovementControls() {
        battleBuddyButton.active = npc.canEnterBattleMode();
        battleBuddyButton.visible = npc.isPaused() || npc.isFollowing();
        battleBuddyButton.setMessage(Text.literal(npc.isBattleBuddy() ? "Battle: On" : "Battle: Off"));
        wanderSlider.visible = !npc.isPaused() && !npc.isFollowing();
    }

    private void openSkinTab(AbstractNPCScreen screen) {
        screen.battleBuddy = battleBuddy;
        screen.wanderRadius = wanderRadius;
        MinecraftClient.getInstance().setScreen(screen);
    }

    @Override
    public void close() {
        if (MinecraftClient.getInstance().player != null) {
            if (!save) {
                npc.setFollowing(follow);
                npc.setPaused(stay);
                npc.setBattleBuddy(battleBuddy);
                super.close();
                return;
            }

            NPCDataPayload payload = new NPCDataPayload(
                    npc.getUuid(),
                    nameInputField.getText(),
                    npc.isPaused(),
                    npc.isFollowing(),
                    npc.isBattleBuddy(),
                    wanderRadius
            );
            ClientPlayNetworking.send(payload);

            if (selectedVariantIndex >= 0) {
                SkinIdentifier selectedSkin = NPCUtil.getNPCTexture(selectedVariantIndex);
                if (selectedSkin.custom()) {
                    ClientPlayNetworking.send(new ChangeSkinPayload(npc.getUuid(), selectedSkin.slim(), selectedSkin));
                } else {
                    ClientPlayNetworking.send(new ChangeBaseSkinPayload(npc.getUuid(), selectedVariantIndex));
                }
            }
        }

        super.close();
    }

    private void renderVanillaScrollBar(DrawContext context) {
        int containerWidth = 256;
        int containerHeight = 166;
        int containerX = customizerLeft();
        int containerY = (this.height - containerHeight) / 2;

        int scrollBarX = containerX + 70; // Positioned near the right edge of the container
        int scrollBarY = containerY + 38; // Start 10 pixels below the top of the container
        int scrollBarHeight = containerHeight - 51; // Adjust for padding (20 pixels)

        context.fill(scrollBarX, scrollBarY, scrollBarX + 6, scrollBarY + scrollBarHeight, 0xFF202020);
        context.fill(scrollBarX + 1, this.scrollbarY, scrollBarX + 5, this.scrollbarY + this.scrollbarHeight, 0xFFAAAAAA);
    }


    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        // Container dimensions
        int containerWidth = 256;
        int containerX = customizerLeft();

        // Scroll bar position
        int scrollBarX = containerX + 70; // Match `renderVanillaScrollBar`
        // Match `renderVanillaScrollBar`

        // Check if clicking within the scroll handle
        if (mouseX >= scrollBarX && mouseX <= scrollBarX + 6 && mouseY >= this.scrollbarY && mouseY <= this.scrollbarY + this.scrollbarHeight) {
            this.isScrolling = true;

            // Capture the click offset within the scroll handle
            this.scrollbarGrabOffset = (int) (mouseY - this.scrollbarY);
            return true;
        }
        if (button == 0) {
            int end = Math.min(toRender.size(), startVariantIndex + 6);
            for (int index = startVariantIndex; index < end; index++) {
                if (isOverVariant(mouseX, mouseY, variantX(index), variantY(index))) {
                    selectedVariant = index;
                    selectedVariantIndex = toRender.get(index);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubleClick);
    }

    private int variantX(int index) {
        int column = (index - startVariantIndex) % 3;
        return customizerLeft() + 77 + column * (COLUMN_WIDTH / 3 - 4);
    }

    private int variantY(int index) {
        int row = (index - startVariantIndex) / 3;
        return (height - 166) / 2 + 61 + row * ENTITY_SPACING;
    }

    private boolean isOverVariant(double mouseX, double mouseY, int x, int y) {
        int left = x + 5;
        int top = y - 24;
        return mouseX >= left && mouseX < left + 39
                && mouseY >= top && mouseY < top + ENTITY_SPACING;
    }

    private void renderCenterPreview(DrawContext context, int mouseX, int mouseY) {
        if (previewCenter == null) {
            previewCenter = createBaseCenterPreviewNPC();
        }
        NPCEntity previewNPC = previewCenter;

        // Determine which skin/variant to preview
        int variantToRender = (selectedVariantIndex == -1) ? originalVariant : selectedVariantIndex;
        if (variantToRender >= 0) {
            previewNPC.getSkinManager().setIdSkin(NPCUtil.getNPCTexture(variantToRender));
        }

        //Disable AI and Silent
        previewNPC.setAiDisabled(true);
        previewNPC.setSilent(true);

        // GUI size and position
        int guiWidth = 256;
        int guiHeight = 166;
        int guiX = customizerLeft();
        int guiY = (this.height - guiHeight) / 2;

        //center preview position
        int previewX = guiX + 36;
        int previewY = guiY + (guiHeight / 2) + 34;

        // Calculate head rotation to follow the mouse
        float deltaX = (float) (mouseX - previewX);
        float deltaY = (float) (mouseY - previewY);

        // Set head yaw (horizontal rotation) and pitch (vertical rotation) for more subtle movements
        float sensitivityFactor = 2.0F; // Higher value means more subtle movements
        float targetHeadYaw = (-(float) Math.atan2(deltaX, 50.0) * (180F / (float) Math.PI)) / sensitivityFactor;
        float targetPitch = ((float) Math.atan2(deltaY, 50.0) * (180F / (float) Math.PI)) / sensitivityFactor;

        // Clamp the pitch to prevent extreme angles (e.g., head flipping)
        targetHeadYaw = Math.max(-35.0F, Math.min(35.0F, targetHeadYaw));
        targetPitch = Math.max(-30.0F, Math.min(30.0F, targetPitch));

        smoothHeadYaw += (targetHeadYaw - smoothHeadYaw) * 0.15F;
        smoothPitch += (targetPitch - smoothPitch) * 0.15F;

        float bodyYaw = smoothHeadYaw * 0.1F;

        previewNPC.setYaw(bodyYaw);
        previewNPC.bodyYaw = bodyYaw;
        previewNPC.setHeadYaw(smoothHeadYaw);
        previewNPC.setPitch(smoothPitch);

        // Render the entity
        renderEntity(context, previewX, previewY, 35, previewNPC);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        double mouseY = click.y();
        if (this.isScrolling) {

            int containerHeight = 166;
            int containerY = (this.height - containerHeight) / 2;

            // Scroll bar position and height
            int scrollBarY = containerY + 40; // Match `renderVanillaScrollBar` and `updateScrollBarDimensions`
            int scrollBarHeight = containerHeight - 55;

            // Adjust relativeY to account for the grab offset
            float relativeY = (float) (mouseY - scrollBarY - this.scrollbarGrabOffset);
            float scrollPercent = relativeY / (scrollBarHeight - this.scrollbarHeight);

            // Calculate new scrollOffset and clamp
            this.scrollOffset = Math.max(0, Math.min((int) (scrollPercent * maxScrollOffset), maxScrollOffset));

            // Snap scroll offset to the nearest row
            this.scrollOffset = (this.scrollOffset / ENTITY_SPACING) * ENTITY_SPACING;

            updateScrollBarDimensions();
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        this.scrollOffset = (short) Math.max(0, Math.min(this.scrollOffset - (int) (verticalAmount * ENTITY_SPACING), maxScrollOffset));
        updateScrollBarDimensions();
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.isScrolling = false;

        // Reset the grab offset after releasing the scroll bar
        this.scrollbarGrabOffset = 0;
        return super.mouseReleased(click);
    }


    private void renderVariants(DrawContext context, int mouseX, int mouseY) {
        int end = Math.min(toRender.size(), startVariantIndex + 6);
        for (int index = startVariantIndex; index < end; index++) {
            renderVariantPreview(context, variantX(index), variantY(index), index, mouseX, mouseY);
        }
    }

    private void renderVariantPreview(DrawContext context, int x, int y, int variantIndex, int mouseX, int mouseY) {
        NPCEntity previewNPC = createPreviewNPC(variantIndex);

        previewNPC.setHeadYaw(0.0F);
        previewNPC.setYaw(0.0F);
        previewNPC.bodyYaw = 0.0F;
        previewNPC.setPitch(0.0F);

        // Container dimensions
        int containerWidth = 256;
        int containerHeight = 166;
        int containerX = customizerLeft();
        int containerY = (this.height - containerHeight) / 2;

        // Clip rendering to the container bounds
        int maxX = containerX + containerWidth;
        int maxY = containerY + containerHeight;

        // Adjust the hover box dimensions
        int adjustedX = x + 5; // Narrow the hover box by reducing 1 pixel from the left
        int adjustedY = y - 24; // Move the top of the box higher
        int entityWidth = 39;   // Set a fixed width (e.g., 50 pixels)
        int entityHeight = ENTITY_SPACING;  // Set a fixed height (e.g., 50 pixels)

        // Ensure the variant preview stays within the container bounds
        if (adjustedX + entityWidth > maxX || adjustedX < containerX)
            return; // Skip rendering if out of bounds horizontally
        if (adjustedY + entityHeight > maxY || adjustedY < containerY)
            return; // Skip rendering if out of bounds vertically

        // Render the entity preview
        renderEntity(context, x + ENTITY_PREVIEW_SIZE, y + (ENTITY_SPACING / 2), ENTITY_PREVIEW_SIZE, previewNPC);
        // Check if the mouse is hovering over this variant
        if (isOverVariant(mouseX, mouseY, x, y)) {
            // Draw a white rectangle outline around the entity preview by filling in each edge
            int outlineThickness = 2; // Thickness of the outline

            // Top border
            context.fill(adjustedX, adjustedY,
                    adjustedX + entityWidth, adjustedY + outlineThickness,
                    0xFFFFFFFF);
            // Bottom border
            context.fill(adjustedX, adjustedY + entityHeight - outlineThickness,
                    adjustedX + entityWidth, adjustedY + entityHeight,
                    0xFFFFFFFF);
            // Left border
            context.fill(adjustedX, adjustedY,
                    adjustedX + outlineThickness, adjustedY + entityHeight,
                    0xFFFFFFFF);
            // Right border
            context.fill(adjustedX + entityWidth - outlineThickness, adjustedY,
                    adjustedX + entityWidth, adjustedY + entityHeight,
                    0xFFFFFFFF);
        }
    }

    private NPCEntity createPreviewNPC(int variantIndex) {
        World world = MinecraftClient.getInstance().world;

        @SuppressWarnings("unchecked")// Create a new preview NPC
        NPCEntity previewNPC = new NPCEntity((EntityType<? extends PathAwareEntity>) npc.getType(), world);

        //we set the slim variant
        previewNPC.getSkinManager().setIdSkin(NPCUtil.getNPCTexture(toRender.get(variantIndex)));

        // These properties disable animations and sounds during preview
        previewNPC.setAiDisabled(true);
        previewNPC.setSilent(true);
        previewNPC.setHeadYaw(0.0F);

        return previewNPC;
    }

    private NPCEntity createCenterPreviewNPC(int skinId) {
        World world = MinecraftClient.getInstance().world;

        @SuppressWarnings("unchecked")// Create a new preview NPC
        NPCEntity previewNPC = new NPCEntity((EntityType<? extends PathAwareEntity>) npc.getType(), world);

        //we set the slim variant
        previewNPC.getSkinManager().setIdSkin(NPCUtil.getNPCTexture(skinId));

        // These properties disable animations and sounds during preview
        previewNPC.setAiDisabled(true);
        previewNPC.setSilent(true);
        previewNPC.setHeadYaw(0.0F);

        return previewNPC;
    }

    private NPCEntity createBaseCenterPreviewNPC() {
        World world = MinecraftClient.getInstance().world;

        @SuppressWarnings("unchecked")// Create a new preview NPC
        NPCEntity previewNPC = new NPCEntity((EntityType<? extends PathAwareEntity>) npc.getType(), world);

        //we set the slim variant
        previewNPC.getSkinManager().setIdSkin(npc.getSkinManager().getIdSkin());

        // These properties disable animations and sounds during preview
        previewNPC.setAiDisabled(true);
        previewNPC.setSilent(true);
        previewNPC.setHeadYaw(0.0F);

        return previewNPC;
    }

    @SuppressWarnings("unchecked")
    private void renderEntity(DrawContext context, int x, int y, int scale, Entity entity) {
        if (!(entity instanceof LivingEntity living)) return;

        MinecraftClient client = MinecraftClient.getInstance();
        EntityRenderManager dispatcher = client.getEntityRenderDispatcher();

        EntityRenderer<LivingEntity, ? extends EntityRenderState> renderer =
                (EntityRenderer<LivingEntity, ? extends EntityRenderState>) dispatcher.getRenderer(living);

        boolean isPreview = (scale > 30); // Center-Preview higher (~35), varianten are lower (~25)
        renderCaptured(renderer, living, context, x, y, scale, client, isPreview);
    }


    private <S extends EntityRenderState> void renderCaptured(
            EntityRenderer<LivingEntity, S> renderer,
            LivingEntity living,
            DrawContext context,
            int x, int y, int scale,
            MinecraftClient client,
            boolean isPreview) {

        S renderState = renderer.createRenderState();
        renderer.updateRenderState(living, renderState, client.getRenderTickCounter().getTickProgress(false));

        // only for CenterPreview
        if (isPreview && renderState instanceof net.minecraft.client.render.entity.state.LivingEntityRenderState ls) {
            // use Entity
            float headYaw = living.headYaw;
            float pitch = living.getPitch();
            float bodyYaw = headYaw * 0.1F;

            ls.bodyYaw = bodyYaw;
            ls.relativeHeadYaw = headYaw - bodyYaw;
            ls.pitch = pitch;
        }

        //rotation fix
        Vector3f translation = new Vector3f(0f, 0f, 0f);
        Quaternionf rotation = new Quaternionf();

        //need to rotate 180°
        if (isPreview) {
            rotation.rotateZ((float) Math.toRadians(180f))
                    .rotateY((float) Math.toRadians(192.5f));
                    //.rotateX((float) Math.toRadians(-3.5f));
        } else {
            rotation.rotateZ((float) Math.toRadians(180f))
                    .rotateY((float) Math.toRadians(165f));
                    //.rotateX((float) Math.toRadians(7f));
        }

        Quaternionf cameraAngle = new Quaternionf().rotationX((float) Math.toRadians(18f));

        context.addEntity(renderState, scale, translation, rotation, cameraAngle,
                x - scale, y - (int)(scale * 2.5f), x + scale, y + (int)(scale * 2.5f));
    }
    public AbstractNPCScreen(NPCEntity npc, int selected, int defaultSkin, int selectedVariantIndex,
                             boolean follow, boolean stay, boolean battleBuddy, float wanderRadius) {
        super(npc, Text.literal("Change NPC Variant"));
        this.npc = npc;
        this.selectedVariant = selected;
        toRender = getSkinsToRender();
        this.selectedVariantIndex = selectedVariantIndex;
        this.originalVariant = NPCUtil.getSkins().indexOf(npc.getSkinManager().getIdSkin());
        this.defaultSkin = defaultSkin;
        this.follow = follow;
        this.stay = stay;
        this.battleBuddy = battleBuddy;
        this.wanderRadius = Math.round(wanderRadius);
    }
    public AbstractNPCScreen(NPCEntity npc, int selected, int defaultSkin, int selectedVariantIndex,
                             boolean follow, boolean stay) {
        this(npc, selected, defaultSkin, selectedVariantIndex, follow, stay,
                npc.isBattleBuddy(), npc.getWanderRadius());
    }
}