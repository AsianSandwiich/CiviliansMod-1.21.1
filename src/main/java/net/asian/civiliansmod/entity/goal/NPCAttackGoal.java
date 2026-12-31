package net.asian.civiliansmod.entity.goal;

import net.minecraft.entity.player.PlayerEntity;
import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;

public class NPCAttackGoal extends MeleeAttackGoal {
    private final NPCEntity npc;

    public NPCAttackGoal(NPCEntity npc, double speed, boolean pauseWhenMobIdle) {
        super(npc, speed, pauseWhenMobIdle);
        this.npc = npc;
    }

    @Override
    public boolean canStart() {
        // Only attack when in battle buddy mode and has a target
        if (npc.isDowned() || npc.isPaused() || !npc.isBattleBuddy()) {
            return false;
        }
        
        LivingEntity target = npc.getTarget();
        if (target == null || target == npc.getFollowPlayer() || !target.isAlive()) {
            return false;
        }
        
        return isNearFollowPlayer(7.0) && super.canStart();
    }

    @Override
    public boolean shouldContinue() {
        return !npc.isDowned() && !npc.isPaused() && npc.isBattleBuddy() && npc.getTarget() != npc.getFollowPlayer()
                && isNearFollowPlayer(8.0) && super.shouldContinue();
    }

    private boolean isNearFollowPlayer(double distance) {
        PlayerEntity player = npc.getFollowPlayer();
        return player != null && player.isAlive() && npc.squaredDistanceTo(player) <= distance * distance;
    }
}
