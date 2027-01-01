package net.asian.civiliansmod.renderer;

import net.asian.civiliansmod.entity.NPCEntity;
import net.asian.civiliansmod.model.NPCModel;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import static net.asian.civiliansmod.CiviliansModClient.SLIM_ENTITY_MODEL_LAYER;
import static net.asian.civiliansmod.CiviliansModClient.WIDE_ENTITY_MODEL_LAYER;

public class NPCRenderer extends MobEntityRenderer<NPCEntity, NPCModel<NPCEntity>> {
    private final NPCModel<NPCEntity> defaultModel;
    private final NPCModel<NPCEntity> slimModel;

    public NPCRenderer(EntityRendererFactory.Context context) {
        super(context, new NPCModel<>(context.getPart(WIDE_ENTITY_MODEL_LAYER), false), 0.5F);
        defaultModel = model;
        slimModel = new NPCModel<>(context.getPart(SLIM_ENTITY_MODEL_LAYER), true);
        addFeature(new HeldItemFeatureRenderer<NPCEntity, NPCModel<NPCEntity>>(this, context.getHeldItemRenderer()) {
            @Override
            public void render(MatrixStack matrices, VertexConsumerProvider vertices, int light, NPCEntity npc,
                               float limbAngle, float limbDistance, float tickDelta, float animationProgress,
                               float headYaw, float headPitch) {
                if (!npc.isDowned()) {
                    super.render(matrices, vertices, light, npc, limbAngle, limbDistance, tickDelta,
                            animationProgress, headYaw, headPitch);
                }
            }
        });
    }

    @Override
    public Identifier getTexture(NPCEntity npc) {
        return npc.getSkinManager().getIdSkin().id();
    }

    @Override
    public void render(NPCEntity npc, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertices, int light) {
        model = npc.getSkinManager().getIdSkin().slim() ? slimModel : defaultModel;
        super.render(npc, yaw, tickDelta, matrices, vertices, light);
    }

    @Override
    protected void setupTransforms(NPCEntity npc, MatrixStack matrices, float animationProgress,
                                   float bodyYaw, float tickDelta, float scale) {
        super.setupTransforms(npc, matrices, animationProgress, bodyYaw, tickDelta, scale);
        if (npc.isDowned()) {
            matrices.translate(0, 0.26, -0.82);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
        }
    }

    @Override
    protected boolean hasLabel(NPCEntity npc) {
        if (!npc.isDowned()) return super.hasLabel(npc);
        return !npc.isInvisible() && dispatcher.getSquaredDistanceToCamera(npc) <= 256;
    }

    @Override
    protected void renderLabelIfPresent(NPCEntity npc, Text text, MatrixStack matrices,
                                        VertexConsumerProvider vertices, int light, float tickDelta) {
        if (!npc.isDowned()) {
            super.renderLabelIfPresent(npc, text, matrices, vertices, light, tickDelta);
            return;
        }

        Text prompt = Text.translatable("civilians.battle_buddy.revive_hint", Text.keybind("key.use"))
                .formatted(Formatting.GOLD);
        super.renderLabelIfPresent(npc, prompt, matrices, vertices, LightmapTextureManager.MAX_LIGHT_COORDINATE, tickDelta);
    }

    @Override
    protected void scale(NPCEntity npc, MatrixStack matrices, float tickDelta) {
        matrices.scale(0.945F, 0.945F, 0.945F);
        super.scale(npc, matrices, tickDelta);
    }
}
