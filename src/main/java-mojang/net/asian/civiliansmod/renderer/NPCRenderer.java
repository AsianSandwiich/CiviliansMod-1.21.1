package net.asian.civiliansmod.renderer;

import net.minecraft.world.phys.Vec3;

import net.minecraft.util.LightCoordsUtil;

import net.minecraft.network.chat.Component;

import net.minecraft.ChatFormatting;

import com.mojang.math.Axis;

import net.minecraft.client.renderer.item.ItemModelResolver;

import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;

import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;

import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.model.NPCModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class NPCRenderer extends MobRenderer<NPCEntity, NPCRenderState, NPCModel> {
    private static final double REVIVE_HINT_RANGE_SQUARED = 16.0 * 16.0;

    // Entity model layers for default and slim models
    public static final ModelLayerLocation DEFAULT_ENTITY_MODEL_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath("civiliansmod", "npc_default"), "main");
    public static final ModelLayerLocation SLIM_ENTITY_MODEL_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath("civiliansmod", "npc_slim"), "main");

    // Cached models for performance
    private final NPCModel defaultModel;
    private final NPCModel slimModel;
    private final ItemModelResolver itemModelResolver;

    // Constructor
    public NPCRenderer(EntityRendererProvider.Context context) {
        // Set the default model and shadow size
        super(context, new NPCModel(context.bakeLayer(DEFAULT_ENTITY_MODEL_LAYER), false), 0.5F);

        // Cache both default and slim models for reuse
        this.defaultModel = new NPCModel(context.bakeLayer(DEFAULT_ENTITY_MODEL_LAYER), false);
        this.slimModel = new NPCModel(context.bakeLayer(SLIM_ENTITY_MODEL_LAYER), true);
        this.itemModelResolver = context.getItemModelResolver();
        addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public NPCRenderState createRenderState() {
        return new NPCRenderState();
    }

    /**
     * Adjusts the rendering model (default vs. slim) dynamically based on the entity's variant.
     */
    @Override
    public void submit(NPCRenderState livingEntityRenderState, PoseStack matrixStack, SubmitNodeCollector vertexConsumerProvider, CameraRenderState camera) {
        this.model = livingEntityRenderState.slim ? slimModel : defaultModel;
        super.submit(livingEntityRenderState, matrixStack, vertexConsumerProvider, camera);
    }

    /**
     * Scales the NPC entity slightly for both slim and default models.
     */
    @Override
    protected void setupRotations(NPCRenderState state, PoseStack poses, float bodyYaw, float scale) {
        super.setupRotations(state, poses, bodyYaw, scale);
        if (state.downed) {
            poses.translate(0, 0.26, -0.82);
            poses.rotateDegrees(Axis.XP, 90.0F);
        }
    }

    @Override
    protected void submitNameDisplay(NPCRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.downed && !state.isInvisible && state.distanceToCameraSq <= REVIVE_HINT_RANGE_SQUARED) {
            Component hint = Component.translatable("civilians.battle_buddy.revive_hint", Component.keybind("key.use"))
                    .withStyle(ChatFormatting.GOLD);
            Vec3 attachment = new Vec3(0, state.boundingBoxHeight + 0.32, 0);
            collector.submitNameTag(poses, attachment, 0, hint, false, LightCoordsUtil.FULL_BRIGHT, camera);
            return;
        }
        super.submitNameDisplay(state, poses, collector, camera);
    }

    @Override
    protected void scale(NPCRenderState livingEntityRenderState, PoseStack matrixStack) {
        float scale = 0.945F;
        matrixStack.scale(scale, scale, scale);
        super.scale(livingEntityRenderState, matrixStack);
    }

    /**
     * Dynamically assigns the appropriate texture based on the NPC's variant.
     */
    @Override
    public Identifier getTextureLocation(NPCRenderState livingEntityRenderState) {
        return livingEntityRenderState.texture;
    }

    @Override
    public void extractRenderState(NPCEntity livingEntity, NPCRenderState livingEntityRenderState, float f) {
        super.extractRenderState(livingEntity, livingEntityRenderState, f);
        ArmedEntityRenderState.extractArmedEntityRenderState(livingEntity, livingEntityRenderState, itemModelResolver, f);
        livingEntityRenderState.texture = livingEntity.getSkinManager().getIdSkin().id();
        livingEntityRenderState.slim = livingEntity.getSkinManager().getIdSkin().slim();
        livingEntityRenderState.downed = livingEntity.isDowned();
        if (livingEntityRenderState.downed) {
            livingEntityRenderState.walkAnimationSpeed = 0.0F;
            livingEntityRenderState.swingAnimation = 0.0F;
            livingEntityRenderState.xRot = 0.0F;
            livingEntityRenderState.yRot = 0.0F;
            livingEntityRenderState.rightHandItemState.clear();
            livingEntityRenderState.leftHandItemState.clear();
        }
    }
}