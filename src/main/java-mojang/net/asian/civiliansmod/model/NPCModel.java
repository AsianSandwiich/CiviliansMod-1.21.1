package net.asian.civiliansmod.model;

import net.asian.civiliansmod.renderer.NPCRenderState;
import com.mojang.logging.LogUtils;
import net.minecraft.util.Util;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.RandomSource;
import net.fabricmc.loader.api.FabricLoader;
import java.util.List;
import org.slf4j.Logger;

public class NPCModel extends HumanoidModel<NPCRenderState> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final java.util.Set<String> warnedMods = new java.util.HashSet<>();

    private final List<ModelPart> parts;
    public final ModelPart leftSleeve;
    public final ModelPart rightSleeve;
    public final ModelPart leftPants;
    public final ModelPart rightPants;
    public final ModelPart jacket;
    private final boolean thinArms;

    public NPCModel(ModelPart modelPart, boolean thinArms) {
        super(modelPart, RenderTypes::entityTranslucent);
        this.thinArms = thinArms;

        this.leftSleeve = this.leftArm.getChild("left_sleeve");
        this.rightSleeve = this.rightArm.getChild("right_sleeve");
        this.leftPants = this.leftLeg.getChild("left_pants");
        this.rightPants = this.rightLeg.getChild("right_pants");
        this.jacket = this.body.getChild("jacket");
        this.parts = List.of(this.head, this.body, this.leftArm, this.rightArm, this.leftLeg, this.rightLeg);
    }

    public static MeshDefinition getTexturedModelData(CubeDeformation dilation, boolean thinArms) {
        MeshDefinition modelData = HumanoidModel.createMesh(dilation, 0.0F);
        PartDefinition modelPartData = modelData.getRoot();

        if (thinArms) {
            PartDefinition leftArm = modelPartData.addOrReplaceChild("left_arm",
                    CubeListBuilder.create().texOffs(32, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, dilation),
                    PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));

            PartDefinition rightArm = modelPartData.addOrReplaceChild("right_arm",
                    CubeListBuilder.create().texOffs(40, 16)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, dilation),
                    PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));

            leftArm.addOrReplaceChild("left_sleeve",
                    CubeListBuilder.create().texOffs(48, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                    PartPose.ZERO);

            rightArm.addOrReplaceChild("right_sleeve",
                    CubeListBuilder.create().texOffs(40, 32)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                    PartPose.ZERO);
        } else {
            PartDefinition leftArm = modelPartData.addOrReplaceChild("left_arm",
                    CubeListBuilder.create().texOffs(32, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation),
                    PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));

            PartDefinition rightArm = modelPartData.addOrReplaceChild("right_arm",
                    CubeListBuilder.create().texOffs(40, 16)
                            .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation),
                    PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));

            leftArm.addOrReplaceChild("left_sleeve",
                    CubeListBuilder.create().texOffs(48, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                    PartPose.ZERO);

            rightArm.addOrReplaceChild("right_sleeve",
                    CubeListBuilder.create().texOffs(40, 32)
                            .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                    PartPose.ZERO);
        }

        PartDefinition leftLeg = modelPartData.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(16, 48)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation),
                PartPose.offsetAndRotation(1.9F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));

        PartDefinition rightLeg = modelPartData.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation),
                PartPose.offsetAndRotation(-1.9F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));

        leftLeg.addOrReplaceChild("left_pants",
                CubeListBuilder.create().texOffs(0, 48)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                PartPose.ZERO);

        rightLeg.addOrReplaceChild("right_pants",
                CubeListBuilder.create().texOffs(0, 32)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                PartPose.ZERO);

        PartDefinition body = modelPartData.getChild("body");
        body.addOrReplaceChild("jacket",
                CubeListBuilder.create().texOffs(16, 32)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, dilation.extend(0.25F)),
                PartPose.ZERO);

        return modelData;
    }

    @Override
    public void setupAnim(NPCRenderState playerEntityRenderState) {
        if (playerEntityRenderState == null) {
            setAllVisible(false);
            return;
        }
        try {
                super.setupAnim(playerEntityRenderState);
            } catch (Throwable e) {
                String culprit = findCulpritMod(e);

                // only one error, not spamming the console
                if (warnedMods.add(culprit)) {
                    LOGGER.warn("[Civilians] Another Mod tried to inject into Civilians code via Mixin! "
                            + "Please report this to the Mod Developer for compatibility. Likely culprit: {}", culprit, e);
                }
            //default
            this.body.visible = true;
            this.head.visible = true;
            this.leftArm.visible = true;
            this.rightArm.visible = true;
            this.leftLeg.visible = true;
            this.rightLeg.visible = true;

            //optional visibility from parts
            this.hat.visible = false;
            this.jacket.visible = false;
            this.leftSleeve.visible = false;
            this.rightSleeve.visible = false;
            this.leftPants.visible = false;
            this.rightPants.visible = false;
            }
            updateVisibility(playerEntityRenderState);
    }

private void updateVisibility(NPCRenderState playerEntityRenderState) {
    setAllVisible(!playerEntityRenderState.spectator);
    this.hat.visible = playerEntityRenderState.hatVisible;
    this.jacket.visible = playerEntityRenderState.jacketVisible;
    this.leftPants.visible = playerEntityRenderState.leftPantsLegVisible;
    this.rightPants.visible = playerEntityRenderState.rightPantsLegVisible;
    this.leftSleeve.visible = playerEntityRenderState.leftSleeveVisible;
    this.rightSleeve.visible = playerEntityRenderState.rightSleeveVisible;
}

    public void setAllVisible(boolean visible) {
        this.head.visible = this.hat.visible = this.body.visible = visible;
        this.leftArm.visible = this.rightArm.visible = visible;
        this.leftLeg.visible = this.rightLeg.visible = visible;
        this.leftSleeve.visible = visible;
        this.rightSleeve.visible = visible;
        this.leftPants.visible = visible;
        this.rightPants.visible = visible;
        this.jacket.visible = visible;
    }

    public ModelPart getRandomPart(RandomSource random) {
        return Util.getRandom(this.parts, random);
    }

    private String findCulpritMod(Throwable t) {
        //get modID Cached...
        List<String> modIds = FabricLoader.getInstance()
                .getAllMods()
                .stream()
                .map(mod -> mod.getMetadata().getId())
                .toList();
        Throwable current = t;
        while (current != null) {
            for (StackTraceElement ste : current.getStackTrace()) {
                String classPartName = ste.getClassName();

                // ignore own and vanilla part
                if (classPartName.startsWith("net.asian.civiliansmod")) continue;
                if (classPartName.startsWith("net.minecraft")) continue;

                for (String modId : modIds) {
                    if (classPartName.startsWith(modId)) {
                        return modId;
                    }
                }
                String[] parts = classPartName.split("\\.");
                for (String part : parts) {
                    if (part.equals("com") || part.equals("org") || part.equals("net")) continue;
                    return part;
                }
            }
            current = current.getCause();
        }
        return "Unknown Mod";
    }
}