package net.asian.civiliansmod.entity.goal;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.player.PlayerEntity;
import java.util.EnumSet;

public class NPCDefendOwnerGoal extends TrackTargetGoal {
    private final NPCEntity npc;
    private LivingEntity attacker;
    private PlayerEntity protectedPlayer;
    private int lastHandledHit;

    public NPCDefendOwnerGoal(NPCEntity npc) {
        super(npc, false);
        this.npc = npc;
        setControls(EnumSet.of(Control.TARGET));
    }

    @Override
    public boolean canStart() {
        PlayerEntity player = npc.getFollowPlayer();
        if (npc.isDowned() || !npc.isBattleBuddy() || player == null || !player.isAlive()) return false;

        int hit = player.getLastAttackedTime();
        LivingEntity candidate = player.getAttacker();
        if ((player == protectedPlayer && hit == lastHandledHit) || player.age - hit > 100
                || candidate == npc || !canTrack(candidate, TargetPredicate.DEFAULT)) {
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
    public boolean shouldContinue() {
        return !npc.isDowned() && npc.isBattleBuddy() && npc.getFollowPlayer() == protectedPlayer
                && protectedPlayer.isAlive() && super.shouldContinue();
    }
}
