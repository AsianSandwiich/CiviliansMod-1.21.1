package net.asian.civiliansmod.entity.goal;

import java.util.Set;

import java.util.List;

import java.util.HashSet;

import net.minecraft.block.DoorBlock;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;

public class NPCWanderGoal extends Goal {
    private static final int ROUTE_LOOKAHEAD = 6;
    private final NPCEntity npc;
    private Path path;
    private boolean returningToRange;

    public NPCWanderGoal(NPCEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    public boolean canStart() {
        if (!canWander()) return false;

        Vec3d center = npc.getWanderCenter();
        double radius = npc.getWanderRadius();
        double radiusSquared = radius * radius;
        if (horizontalDistanceSquared(npc.getX(), npc.getZ(), center) > radiusSquared) {
            Path returnPath = npc.getNavigation().findPathTo(BlockPos.ofFloored(center), 0);
            if (returnPath != null && returnPath.getEnd() != null) {
                var end = returnPath.getEnd();
                if (horizontalDistanceSquared(end.x + 0.5, end.z + 0.5, center)
                        < horizontalDistanceSquared(npc.getX(), npc.getZ(), center)) {
                    path = returnPath;
                    returningToRange = true;
                    return true;
                }
            }
            return false;
        }
        if (npc.getRandom().nextInt(toGoalTicks(120)) != 0) return false;

        List<NPCEntity> neighbors = npc.getEntityWorld().getEntitiesByClass(NPCEntity.class,
                npc.getBoundingBox().expand(8.0, 1.0, 8.0), other -> other != npc && other.isAlive());
        Set<BlockPos> busySteps = new HashSet<>();
        Set<BlockPos> busyDestinations = new HashSet<>();
        for (NPCEntity other : neighbors) {
            Path route = other.getNavigation().getCurrentPath();
            if (route == null || route.isFinished()) continue;
            busyDestinations.add(route.getTarget());
            int next = route.getCurrentNodeIndex();
            for (int i = next; i < Math.min(next + ROUTE_LOOKAHEAD, route.getLength()); i++) {
                busySteps.add(route.getNodePos(i));
            }
        }

        Path best = null;
        int bestPenalty = Integer.MAX_VALUE;
        var navigation = npc.getNavigation();
        for (int attempt = 0; attempt < 8; attempt++) {
            boolean nearby = !neighbors.isEmpty() && attempt % 2 == 0;
            Vec3d origin = nearby ? npc.getEntityPos() : center;
            double searchRadius = nearby ? Math.min(5.0, radius) : radius;
            double angle = npc.getRandom().nextDouble() * 2.0 * Math.PI;
            double distance = Math.sqrt(npc.getRandom().nextDouble()) * searchRadius;
            BlockPos target = BlockPos.ofFloored(origin.x + Math.cos(angle) * distance,
                    npc.getY(), origin.z + Math.sin(angle) * distance);
            if (target.equals(npc.getBlockPos()) || npc.getEntityWorld().getBlockState(target).getBlock() instanceof DoorBlock
                    || horizontalDistanceSquared(target.getX() + 0.5, target.getZ() + 0.5, center) > radiusSquared) {
                continue;
            }
            Path candidate = navigation.findPathTo(target, 0);
            if (candidate == null || !candidate.reachesTarget() || !isInside(candidate, center, radiusSquared)) continue;

            int penalty = crowdPenalty(candidate, neighbors, busySteps, busyDestinations);
            if (penalty < bestPenalty) {
                best = candidate;
                bestPenalty = penalty;
                if (penalty == 0) break;
            }
        }
        if (best == null) return false;

        // Restore the chosen target so navigation can replan toward it if a door changes.
        if (!best.getTarget().equals(navigation.getTargetPos())) {
            best = navigation.findPathTo(best.getTarget(), 0);
            if (best == null || !best.reachesTarget() || !isInside(best, center, radiusSquared)) return false;
        }
        path = best;
        return true;
    }

    private static int crowdPenalty(Path candidate, List<NPCEntity> neighbors,
                                    Set<BlockPos> busySteps, Set<BlockPos> busyDestinations) {
        BlockPos end = candidate.getTarget();
        int penalty = busyDestinations.contains(end) ? 10 : 0;
        for (NPCEntity other : neighbors) {
            if (other.squaredDistanceTo(Vec3d.ofBottomCenter(end)) < 2.25) penalty += 8;
        }
        for (int i = 1; i < Math.min(ROUTE_LOOKAHEAD + 1, candidate.getLength()); i++) {
            if (busySteps.contains(candidate.getNodePos(i))) penalty++;
        }
        return penalty;
    }

    @Override
    public boolean shouldContinue() {
        var navigation = npc.getNavigation();
        if (!canWander() || navigation.isIdle()) return false;
        Path current = navigation.getCurrentPath();
        if (!returningToRange && path != current) {
            double radius = npc.getWanderRadius();
            if (current == null || !isInside(current, npc.getWanderCenter(), radius * radius)) return false;
            path = current;
        }
        return true;
    }

    @Override
    public void start() {
        npc.getNavigation().startMovingAlong(path, 0.7);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        path = null;
        returningToRange = false;
    }

    private boolean canWander() {
        return !npc.isDowned() && !npc.isPaused() && !npc.isFollowing() && !npc.isBattleBuddy();
    }

    private static boolean isInside(Path path, Vec3d center, double radiusSquared) {
        for (int i = 0; i < path.getLength(); i++) {
            var node = path.getNode(i);
            if (horizontalDistanceSquared(node.x + 0.5, node.z + 0.5, center) > radiusSquared) return false;
        }
        return true;
    }

    private static double horizontalDistanceSquared(double x, double z, Vec3d center) {
        double dx = x - center.x;
        double dz = z - center.z;
        return dx * dx + dz * dz;
    }
}
