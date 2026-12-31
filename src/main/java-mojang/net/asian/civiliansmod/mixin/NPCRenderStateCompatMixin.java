package net.asian.civiliansmod.mixin;

import net.asian.civiliansmod.renderer.NPCRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(NPCRenderState.class)
public abstract class NPCRenderStateCompatMixin extends net.minecraft.client.renderer.entity.state.HumanoidRenderState {
    public ItemStack getMainHandItem() {
        return getMainHandItemStack();
    }

    public ItemStack getOffhandItem() {
        return mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT ? leftHandItemStack : rightHandItemStack;
    }
}
