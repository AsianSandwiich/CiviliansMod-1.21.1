package net.asian.civiliansmod.entity.goal;

import java.util.Set;

import java.util.List;

import java.util.HashSet;

import net.minecraft.world.level.block.DoorBlock;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class NPCWanderGoal extends Goal {
    private static final int ROUTE_LOOKAHEAD = 6;
    private final NPCEntity npc;
    private Path path;
    private boolean returningToRange;

    public NPCWanderGoal(NPCEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!canWander()) return false;

        Vec3 center = npc.getWanderCenter();
        double radius = npc.getWanderRadius();
        double radiusSquared = radius * radius;
        if (horizontalDistanceSquared(npc.getX(), npc.getZ(), center) > radiusSquared) {
            Path returnPath = npc.getNavigation().createPath(BlockPos.containing(center), 0);
            if (returnPath != null && returnPath.getEndNode() != null) {
                var end = returnPath.getEndNode();
                if (horizontalDistanceSquared(end.x + 0.5, end.z + 0.5, center)
                        < horizontalDistanceSquared(npc.getX(), npc.getZ(), center)) {
                    path = returnPath;
                    returningToRange = true;
                    return true;
                }
            }
            return false;
        }
        if (npc.getRandom().nextInt(reducedTickDelay(120)) != 0) return false;

        List<NPCEntity> neighbors = npc.level().getEntitiesOfClass(NPCEntity.class,
                npc.getBoundingBox().inflate(8.0, 1.0, 8.0), other -> other != npc && other.isAlive());
        Set<BlockPos> busySteps = new HashSet<>();
        Set<BlockPos> busyDestinations = new HashSet<>();
        for (NPCEntity other : neighbors) {
            Path route = other.getNavigation().getPath();
            if (route == null || route.isDone()) continue;
            busyDestinations.add(route.getTarget());
            int next = route.getNextNodeIndex();
            for (int i = next; i < Math.min(next + ROUTE_LOOKAHEAD, route.getNodeCount()); i++) {
                busySteps.add(route.getNodePos(i));
            }
        }

        Path best = null;
        int bestPenalty = Integer.MAX_VALUE;
        var navigation = npc.getNavigation();
        for (int attempt = 0; attempt < 8; attempt++) {
            boolean nearby = !neighbors.isEmpty() && attempt % 2 == 0;
            Vec3 origin = nearby ? npc.position() : center;
            double searchRadius = nearby ? Math.min(5.0, radius) : radius;
            double angle = npc.getRandom().nextDouble() * 2.0 * Math.PI;
            double distance = Math.sqrt(npc.getRandom().nextDouble()) * searchRadius;
            BlockPos target = BlockPos.containing(origin.x + Math.cos(angle) * distance,
                    npc.getY(), origin.z + Math.sin(angle) * distance);
            if (target.equals(npc.blockPosition()) || npc.level().getBlockState(target).getBlock() instanceof DoorBlock
                    || horizontalDistanceSquared(target.getX() + 0.5, target.getZ() + 0.5, center) > radiusSquared) {
                continue;
            }
            Path candidate = navigation.createPath(target, 0);
            if (candidate == null || !candidate.canReach() || !isInside(candidate, center, radiusSquared)) continue;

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
            best = navigation.createPath(best.getTarget(), 0);
            if (best == null || !best.canReach() || !isInside(best, center, radiusSquared)) return false;
        }
        path = best;
        return true;
    }

    private static int crowdPenalty(Path candidate, List<NPCEntity> neighbors,
                                    Set<BlockPos> busySteps, Set<BlockPos> busyDestinations) {
        BlockPos end = candidate.getTarget();
        int penalty = busyDestinations.contains(end) ? 10 : 0;
        for (NPCEntity other : neighbors) {
            if (other.distanceToSqr(Vec3.atBottomCenterOf(end)) < 2.25) penalty += 8;
        }
        for (int i = 1; i < Math.min(ROUTE_LOOKAHEAD + 1, candidate.getNodeCount()); i++) {
            if (busySteps.contains(candidate.getNodePos(i))) penalty++;
        }
        return penalty;
    }

    @Override
    public boolean canContinueToUse() {
        var navigation = npc.getNavigation();
        if (!canWander() || navigation.isDone()) return false;
        Path current = navigation.getPath();
        if (!returningToRange && path != current) {
            double radius = npc.getWanderRadius();
            if (current == null || !isInside(current, npc.getWanderCenter(), radius * radius)) return false;
            path = current;
        }
        return true;
    }

    @Override
    public void start() {
        npc.getNavigation().moveTo(path, 0.7);
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        path = null;
        returningToRange = false;
    }

    private boolean canWander() {
        return !npc.isPaused() && !npc.isFollowing() && !npc.isBattleBuddy();
    }

    private static boolean isInside(Path path, Vec3 center, double radiusSquared) {
        for (int i = 0; i < path.getNodeCount(); i++) {
            var node = path.getNode(i);
            if (horizontalDistanceSquared(node.x + 0.5, node.z + 0.5, center) > radiusSquared) return false;
        }
        return true;
    }

    private static double horizontalDistanceSquared(double x, double z, Vec3 center) {
        double dx = x - center.x;
        double dz = z - center.z;
        return dx * dx + dz * dz;
    }
}
