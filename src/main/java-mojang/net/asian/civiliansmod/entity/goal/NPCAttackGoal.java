package net.asian.civiliansmod.entity.goal;

import net.minecraft.world.entity.player.Player;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class NPCAttackGoal extends MeleeAttackGoal {
    private final NPCEntity npc;

    public NPCAttackGoal(NPCEntity npc, double speed, boolean pauseWhenMobIdle) {
        super(npc, speed, pauseWhenMobIdle);
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        // Only attack when in battle buddy mode and has a target
        if (npc.isPaused() || !npc.isBattleBuddy()) {
            return false;
        }
        
        LivingEntity target = npc.getTarget();
        if (target == null || target == npc.getFollowPlayer() || !target.isAlive()) {
            return false;
        }
        
        return isNearFollowPlayer(7.0) && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !npc.isPaused() && npc.isBattleBuddy() && npc.getTarget() != npc.getFollowPlayer()
                && isNearFollowPlayer(8.0) && super.canContinueToUse();
    }

    private boolean isNearFollowPlayer(double distance) {
        Player player = npc.getFollowPlayer();
        return player != null && player.isAlive() && npc.distanceToSqr(player) <= distance * distance;
    }
}
