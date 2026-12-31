package net.asian.civiliansmod.entity.goal;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class NPCFollowPlayerGoal extends Goal {
    private static final double FOLLOW_DISTANCE = 4.0;
    private static final double START_APPROACH_DISTANCE = 4.8;
    private static final double STOP_APPROACH_DISTANCE = 3.3;
    private static final double START_BACKING_DISTANCE = 1.7;
    private static final double STOP_BACKING_DISTANCE = 2.7;
    private static final double CATCH_UP_DISTANCE = 9.0;

    private final NPCEntity npc;
    private Player target;
    private Vec3 lastPlayerPosition;
    private Vec3 playerVelocity;
    private Vec3 pathDestination;
    private double groundY;
    private double speed;
    private int pathUpdateDelay;
    private boolean closingGap;
    private boolean backingAway;

    public NPCFollowPlayerGoal(NPCEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Player player = npc.getFollowPlayer();
        if (!canFollow(player)) return false;
        target = player;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return canFollow(target) && target == npc.getFollowPlayer();
    }

    private boolean canFollow(Player player) {
        return npc.isFollowing() && !npc.isPaused() && !npc.isLeashed() && !npc.isPassenger()
                && player != null && player.isAlive() && !player.isSpectator();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        lastPlayerPosition = target.position();
        playerVelocity = Vec3.ZERO;
        pathDestination = null;
        groundY = target.getY();
        speed = 0;
        pathUpdateDelay = 0;
        closingGap = false;
        backingAway = false;
    }

    @Override
    public void tick() {
        Vec3 position = target.position();
        Vec3 movement = position.subtract(lastPlayerPosition).horizontal();
        lastPlayerPosition = position;
        // Filter tick-to-tick changes in sprint speed. Ignore jumps when choosing a path height.
        playerVelocity = playerVelocity.lerp(movement.lengthSqr() <= 1.0 ? movement : Vec3.ZERO, 0.2);
        if (target.onGround() || Math.abs(position.y - groundY) > 2.0) groundY = position.y;

        if (npc.distanceToSqr(target) >= CATCH_UP_DISTANCE * CATCH_UP_DISTANCE && catchUpSafely()) {
            npc.getNavigation().stop();
            pathDestination = null;
            pathUpdateDelay = 0;
            return;
        }

        double playerSpeed = playerVelocity.length();
        Vec3 offset = position.subtract(npc.position()).horizontal();
        double distance = offset.length();
        Vec3 destination;
        double desiredSpeed;

        if (playerSpeed > 0.045) {
            closingGap = false;
            backingAway = false;
            Vec3 travel = playerVelocity.normalize();
            double gap = offset.dot(travel);
            double error = gap - FOLLOW_DISTANCE;
            double correction = Math.abs(error) < 0.65 ? 0 : error * 0.22;
            desiredSpeed = Math.clamp(playerSpeed * 4.5 + correction, 0.0, 2.8);
            // Keep steering toward the player's trail instead of shifting sideways at each jump.
            destination = position.subtract(travel.scale(1.7));
        } else {
            boolean differentHeight = Math.abs(npc.getY() - groundY) > 2.0;
            closingGap = differentHeight || distance > (closingGap ? STOP_APPROACH_DISTANCE : START_APPROACH_DISTANCE);
            backingAway = !closingGap && distance < (backingAway ? STOP_BACKING_DISTANCE : START_BACKING_DISTANCE);
            Vec3 away = directionAwayFromPlayer();
            if (backingAway) {
                destination = position.add(away.scale(3.6));
                desiredSpeed = 0.60;
            } else if (closingGap) {
                destination = position.add(away.scale(1.7));
                desiredSpeed = Math.clamp((distance - STOP_APPROACH_DISTANCE) * 0.4, 0.45, 1.8);
            } else {
                destination = pathDestination;
                desiredSpeed = 0;
            }
        }

        speed += Math.clamp(desiredSpeed - speed, -0.12, 0.085);
        if (speed <= 0.02 || destination == null) {
            npc.getNavigation().stop();
            pathDestination = null;
            pathUpdateDelay = 0;
            return;
        }

        updatePath(new Vec3(destination.x, groundY, destination.z));
    }

    private void updatePath(Vec3 destination) {
        var navigation = npc.getNavigation();
        navigation.setSpeedModifier(speed);
        if (pathUpdateDelay > 0) {
            pathUpdateDelay--;
            return;
        }
        if (pathDestination == null || navigation.isDone() || pathDestination.distanceToSqr(destination) >= 2.25) {
            pathUpdateDelay = 7;
            if (navigation.moveTo(destination.x, destination.y, destination.z, speed)) {
                pathDestination = destination;
            }
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        target = null;
    }

    private Vec3 directionAwayFromPlayer() {
        Vec3 away = npc.position().subtract(target.position()).horizontal().normalize();
        return away.lengthSqr() > 0 ? away : target.getLookAngle().horizontal().normalize().scale(-1);
    }

    private boolean catchUpSafely() {
        if (!(npc.level() instanceof ServerLevel level)) return false;
        Vec3 away = playerVelocity.lengthSqr() > 0.01
                ? playerVelocity.normalize().scale(-1)
                : directionAwayFromPlayer();
        for (int angle = 0; angle < 8; angle++) {
            Vec3 offset = away.yRot(angle * ((float) Math.PI / 4)).scale(FOLLOW_DISTANCE);
            BlockPos near = BlockPos.containing(target.position().add(offset));
            for (int dy = -2; dy <= 1; dy++) {
                BlockPos spot = near.offset(0, dy, 0);
                if (!level.hasChunk(SectionPos.blockToSectionCoord(spot.getX()), SectionPos.blockToSectionCoord(spot.getZ()))
                        || !level.getWorldBorder().isWithinBounds(spot)
                        || WalkNodeEvaluator.getPathTypeStatic(npc, spot) != PathType.WALKABLE) continue;

                Vec3 destination = Vec3.atBottomCenterOf(spot);
                var bounds = npc.getBoundingBox().move(destination.subtract(npc.position()));
                if (level.noCollision(npc, bounds) && !level.containsAnyLiquid(bounds)
                        && level.getEntities(npc, bounds, entity -> entity.isAlive()).isEmpty()) {
                    npc.teleportTo(destination.x, destination.y, destination.z);
                    npc.setDeltaMovement(Vec3.ZERO);
                    return true;
                }
            }
        }
        return false;
    }
}
