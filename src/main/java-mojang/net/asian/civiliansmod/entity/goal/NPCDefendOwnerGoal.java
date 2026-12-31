package net.asian.civiliansmod.entity.goal;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

public class NPCDefendOwnerGoal extends TargetGoal {
    private final NPCEntity npc;
    private LivingEntity attacker;
    private Player protectedPlayer;
    private int lastHandledHit;

    public NPCDefendOwnerGoal(NPCEntity npc) {
        super(npc, false);
        this.npc = npc;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        Player player = npc.getFollowPlayer();
        if (!npc.isBattleBuddy() || player == null || !player.isAlive()) return false;

        int hit = player.getLastHurtByMobTimestamp();
        LivingEntity candidate = player.getLastHurtByMob();
        if ((player == protectedPlayer && hit == lastHandledHit) || player.tickCount - hit > 100
                || candidate == npc || !canAttack(candidate, TargetingConditions.DEFAULT)) {
            return false;
        }
        protectedPlayer = player;
        lastHandledHit = hit;
        attacker = candidate;
        return true;
    }

    @Override
    public void start() {
        npc.setTarget(attacker);
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        return npc.isBattleBuddy() && npc.getFollowPlayer() == protectedPlayer
                && protectedPlayer.isAlive() && super.canContinueToUse();
    }
}
