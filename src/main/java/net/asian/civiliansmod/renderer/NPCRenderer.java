package net.asian.civiliansmod.renderer;

import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.model.NPCModel;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.item.ItemModelManager;

public class NPCRenderer extends MobEntityRenderer<NPCEntity, NPCRenderState, NPCModel> {
    // Entity model layers for default and slim models
    public static final EntityModelLayer DEFAULT_ENTITY_MODEL_LAYER =
            new EntityModelLayer(Identifier.of("civiliansmod", "npc_default"), "main");
    public static final EntityModelLayer SLIM_ENTITY_MODEL_LAYER =
            new EntityModelLayer(Identifier.of("civiliansmod", "npc_slim"), "main");

    // Cached models for performance
    private final NPCModel defaultModel;
    private final NPCModel slimModel;
    private final ItemModelManager itemModels;

    // Constructor
    public NPCRenderer(EntityRendererFactory.Context context) {
        // Set the default model and shadow size
        super(context, new NPCModel(context.getPart(DEFAULT_ENTITY_MODEL_LAYER), false), 0.5F);

        // Cache both default and slim models for reuse
        this.defaultModel = new NPCModel(context.getPart(DEFAULT_ENTITY_MODEL_LAYER), false);
        this.slimModel = new NPCModel(context.getPart(SLIM_ENTITY_MODEL_LAYER), true);
        this.itemModels = context.getItemModelManager();
        addFeature(new HeldItemFeatureRenderer<>(this));
    }

    @Override
    public NPCRenderState createRenderState() {
        return new NPCRenderState();
    }

    /**
     * Adjusts the rendering model (default vs. slim) dynamically based on the entity's variant.
     */
    @Override
    public void render(NPCRenderState livingEntityRenderState, MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i) {
        this.model = livingEntityRenderState.slim ? slimModel : defaultModel;
        super.render(livingEntityRenderState, matrixStack, vertexConsumerProvider, i);
    }

    /**
     * Scales the NPC entity slightly for both slim and default models.
     */
    @Override
    protected void setupTransforms(NPCRenderState state, MatrixStack poses, float yaw, float scale) {
        super.setupTransforms(state, poses, yaw, scale);
        if (state.downed) {
            poses.translate(0, 0.26, -0.82);
            poses.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        }
    }

    @Override
    protected void renderLabelIfPresent(NPCRenderState state, Text text, MatrixStack poses, VertexConsumerProvider vertices, int light) {
        super.renderLabelIfPresent(state, text, poses, vertices, state.downed ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light);
    }

    @Override
    protected void scale(NPCRenderState livingEntityRenderState, MatrixStack matrixStack) {
        float scale = 0.945F;
        matrixStack.scale(scale, scale, scale);
        super.scale(livingEntityRenderState, matrixStack);
    }

    /**
     * Dynamically assigns the appropriate texture based on the NPC's variant.
     */
    @Override
    public Identifier getTexture(NPCRenderState livingEntityRenderState) {
        return livingEntityRenderState.texture;
    }

    @Override
    public void updateRenderState(NPCEntity livingEntity, NPCRenderState livingEntityRenderState, float f) {
        super.updateRenderState(livingEntity, livingEntityRenderState, f);
        BipedEntityRenderer.updateBipedRenderState(livingEntity, livingEntityRenderState, f, itemModels);
        livingEntityRenderState.downed = livingEntity.isDowned();
        if (livingEntityRenderState.downed) {
            livingEntityRenderState.limbSwingAmplitude = 0;
            livingEntityRenderState.handSwingProgress = 0;
            livingEntityRenderState.pitch = 0;
            livingEntityRenderState.relativeHeadYaw = 0;
            livingEntityRenderState.rightHandItemState.clear();
            livingEntityRenderState.leftHandItemState.clear();
            if (!livingEntityRenderState.invisible && livingEntityRenderState.squaredDistanceToCamera <= 256) {
                livingEntityRenderState.displayName = Text.translatable("civilians.battle_buddy.revive_hint", Text.keybind("key.use")).formatted(Formatting.GOLD);
                livingEntityRenderState.nameLabelPos = new Vec3d(0, livingEntity.getHeight() + 0.32, 0);
            }
        }
        livingEntityRenderState.texture = livingEntity.getSkinManager().getIdSkin().id();
        livingEntityRenderState.slim = livingEntity.getSkinManager().getIdSkin().slim();
    }
}