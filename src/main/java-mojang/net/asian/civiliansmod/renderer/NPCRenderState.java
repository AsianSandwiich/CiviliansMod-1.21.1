package net.asian.civiliansmod.renderer;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.parrot.Parrot;
import org.jetbrains.annotations.Nullable;

public class NPCRenderState extends HumanoidRenderState {
    public boolean slim;
    public boolean downed;
    public Identifier texture;
    public boolean spectator;
    public boolean hatVisible = true;
    public boolean jacketVisible = true;
    public boolean leftPantsLegVisible = true;
    public boolean rightPantsLegVisible = true;
    public boolean leftSleeveVisible = true;
    public boolean rightSleeveVisible = true;
    public float glidingTicks;

    @Nullable
    public Component playerName;
    @Nullable
    public Parrot.Variant leftShoulderParrotVariant;
    @Nullable
    public Parrot.Variant rightShoulderParrotVariant;
    public int id;
    public String name = "Steve";
    public final ItemStackRenderState spyglassState = new ItemStackRenderState();

    public NPCRenderState() {
    }

    public float getGlidingProgress() {
        return Math.clamp(this.glidingTicks * this.glidingTicks / 100.0F, 0.0F, 1.0F);
    }
}