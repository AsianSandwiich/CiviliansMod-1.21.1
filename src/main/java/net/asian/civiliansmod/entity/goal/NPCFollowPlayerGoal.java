package net.asian.civiliansmod.entity.goal;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

public class NPCFollowPlayerGoal extends Goal {
    private static final double FOLLOW_DISTANCE = 4.0;
    private static final double START_APPROACH_DISTANCE = 4.8;
    private static final double STOP_APPROACH_DISTANCE = 3.3;
    private static final double START_BACKING_DISTANCE = 1.7;
    private static final double STOP_BACKING_DISTANCE = 2.7;
    private static final double CATCH_UP_DISTANCE = 9.0;

    private final NPCEntity npc;
    private PlayerEntity target;
    private Vec3d lastPlayerPosition;
    private Vec3d playerVelocity;
    private Vec3d pathDestination;
    private double groundY;
    private double speed;
    private int pathUpdateDelay;
    private boolean closingGap;
    private boolean backingAway;

    public NPCFollowPlayerGoal(NPCEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    public boolean canStart() {
        PlayerEntity player = npc.getFollowPlayer();
        if (!canFollow(player)) return false;
        target = player;
        return true;
    }

    @Override
    public boolean shouldContinue() {
        return canFollow(target) && target == npc.getFollowPlayer();
    }

    private boolean canFollow(PlayerEntity player) {
        return !npc.isDowned() && npc.isFollowing() && !npc.isPaused() && !npc.isLeashed() && !npc.hasVehicle()
                && player != null && player.isAlive() && !player.isSpectator();
    }

    @Override
    public boolean shouldRunEveryTick() {
        return true;
    }

    @Override
    public void start() {
        lastPlayerPosition = target.getPos();
        playerVelocity = Vec3d.ZERO;
        pathDestination = null;
        groundY = target.getY();
        speed = 0;
        pathUpdateDelay = 0;
        closingGap = false;
        backingAway = false;
    }

    @Override
    public void tick() {
        Vec3d position = target.getPos();
        Vec3d movement = position.subtract(lastPlayerPosition).multiply(1, 0, 1);
        lastPlayerPosition = position;
        // Filter tick-to-tick changes in sprint speed. Ignore jumps when choosing a path height.
        playerVelocity = playerVelocity.lerp(movement.lengthSquared() <= 1.0 ? movement : Vec3d.ZERO, 0.2);
        if (target.isOnGround() || Math.abs(position.y - groundY) > 2.0) groundY = position.y;

        if (npc.squaredDistanceTo(target) >= CATCH_UP_DISTANCE * CATCH_UP_DISTANCE && catchUpSafely()) {
            npc.getNavigation().stop();
            pathDestination = null;
            pathUpdateDelay = 0;
            return;
        }

        double playerSpeed = playerVelocity.length();
        Vec3d offset = position.subtract(npc.getPos()).multiply(1, 0, 1);
        double distance = offset.length();
        Vec3d destination;
        double desiredSpeed;

        if (playerSpeed > 0.045) {
            closingGap = false;
            backingAway = false;
            Vec3d travel = playerVelocity.normalize();
            double gap = offset.dotProduct(travel);
            double error = gap - FOLLOW_DISTANCE;
            double correction = Math.abs(error) < 0.65 ? 0 : error * 0.22;
            desiredSpeed = net.minecraft.util.math.MathHelper.clamp(playerSpeed * 4.5 + correction, 0.0, 2.8);
            // Keep steering toward the player's trail instead of shifting sideways at each jump.
            destination = position.subtract(travel.multiply(1.7));
        } else {
            boolean differentHeight = Math.abs(npc.getY() - groundY) > 2.0;
            closingGap = differentHeight || distance > (closingGap ? STOP_APPROACH_DISTANCE : START_APPROACH_DISTANCE);
            backingAway = !closingGap && distance < (backingAway ? STOP_BACKING_DISTANCE : START_BACKING_DISTANCE);
            Vec3d away = directionAwayFromPlayer();
            if (backingAway) {
                destination = position.add(away.multiply(3.6));
                desiredSpeed = 0.60;
            } else if (closingGap) {
                destination = position.add(away.multiply(1.7));
                desiredSpeed = net.minecraft.util.math.MathHelper.clamp((distance - STOP_APPROACH_DISTANCE) * 0.4, 0.45, 1.8);
            } else {
                destination = pathDestination;
                desiredSpeed = 0;
            }
        }

        speed += net.minecraft.util.math.MathHelper.clamp(desiredSpeed - speed, -0.12, 0.085);
        if (speed <= 0.02 || destination == null) {
            npc.getNavigation().stop();
            pathDestination = null;
            pathUpdateDelay = 0;
            return;
        }

        updatePath(new Vec3d(destination.x, groundY, destination.z));
    }

    private void updatePath(Vec3d destination) {
        var navigation = npc.getNavigation();
        navigation.setSpeed(speed);
        if (pathUpdateDelay > 0) {
            pathUpdateDelay--;
            return;
        }
        if (pathDestination == null || navigation.isIdle() || pathDestination.squaredDistanceTo(destination) >= 2.25) {
            pathUpdateDelay = 7;
            if (navigation.startMovingTo(destination.x, destination.y, destination.z, speed)) {
                pathDestination = destination;
            }
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        target = null;
    }

    private Vec3d directionAwayFromPlayer() {
        Vec3d away = npc.getPos().subtract(target.getPos()).multiply(1, 0, 1).normalize();
        return away.lengthSquared() > 0 ? away : target.getRotationVec(1.0F).multiply(1, 0, 1).normalize().multiply(-1);
    }

    private boolean catchUpSafely() {
        if (!(npc.getWorld() instanceof ServerWorld level)) return false;
        Vec3d away = playerVelocity.lengthSquared() > 0.01
                ? playerVelocity.normalize().multiply(-1)
                : directionAwayFromPlayer();
        for (int angle = 0; angle < 8; angle++) {
            Vec3d offset = away.rotateY(angle * ((float) Math.PI / 4)).multiply(FOLLOW_DISTANCE);
            BlockPos near = BlockPos.ofFloored(target.getPos().add(offset));
            for (int dy = -2; dy <= 1; dy++) {
                BlockPos spot = near.add(0, dy, 0);
                if (!level.isChunkLoaded(ChunkSectionPos.getSectionCoord(spot.getX()), ChunkSectionPos.getSectionCoord(spot.getZ()))
                        || !level.getWorldBorder().contains(spot)
                        || LandPathNodeMaker.getLandNodeType(npc.getWorld(), spot.mutableCopy()) != PathNodeType.WALKABLE) continue;

                Vec3d destination = Vec3d.ofBottomCenter(spot);
                var bounds = npc.getBoundingBox().offset(destination.subtract(npc.getPos()));
                if (level.isSpaceEmpty(npc, bounds) && !level.containsFluid(bounds)
                        && level.getOtherEntities(npc, bounds, entity -> entity.isAlive()).isEmpty()) {
                    npc.requestTeleport(destination.x, destination.y, destination.z);
                    npc.setVelocity(Vec3d.ZERO);
                    return true;
                }
            }
        }
        return false;
    }
}
