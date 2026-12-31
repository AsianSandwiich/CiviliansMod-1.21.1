package net.asian.civiliansmod.entity.goal;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class CustomDoorGoal extends Goal {
    private static final double REACH_SQUARED = 4.0;
    private final NPCEntity npc;
    private final Map<BlockPos, Block> openedDoors = new HashMap<>();

    public CustomDoorGoal(NPCEntity npc) {
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        return !openedDoors.isEmpty() || findDoorOnPath(npc, npc.getNavigation().getPath(), true) != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        BlockPos pos = findDoorOnPath(npc, npc.getNavigation().getPath(), true);
        if (pos != null) {
            var state = npc.level().getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door && !state.getValue(DoorBlock.OPEN)) {
                door.setOpen(npc, npc.level(), state, pos, true);
                openedDoors.put(pos, door);
            }
        }

        openedDoors.entrySet().removeIf(entry -> closeWhenClear(entry.getKey(), entry.getValue()));
    }

    private boolean closeWhenClear(BlockPos pos, Block originalDoor) {
        var level = npc.level();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || door != originalDoor
                || !state.getValue(DoorBlock.OPEN) || state.getValue(DoorBlock.POWERED)) {
            return true;
        }

        AABB doorway = AABB.encapsulatingFullBlocks(pos, pos.above());
        if (!level.getEntitiesOfClass(LivingEntity.class, doorway.inflate(0.15, 0, 0.15),
                LivingEntity::isAlive).isEmpty()) {
            return false;
        }

        // Leave the door open when another civilian is about to cross it.
        for (NPCEntity other : level.getEntitiesOfClass(NPCEntity.class, doorway.inflate(1.25, 0.5, 1.25))) {
            if (pos.equals(findDoorOnPath(other, other.getNavigation().getPath(), false))) return false;
        }

        door.setOpen(npc, level, state, pos, false);
        return true;
    }

    private static BlockPos findDoorOnPath(NPCEntity civilian, Path path, boolean closedOnly) {
        if (civilian.isPaused() || civilian.isDowned() || path == null || path.isDone()) return null;

        // Only operate on a door on the current route. The movement goal still owns the route.
        int next = path.getNextNodeIndex();
        for (int index = Math.max(0, next - 1); index < Math.min(next + 3, path.getNodeCount()); index++) {
            BlockPos node = path.getNodePos(index);
            var state = civilian.level().getBlockState(node);
            if (!DoorBlock.isWoodenDoor(state)) continue;

            BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? node.below() : node;
            if (civilian.distanceToSqr(Vec3.atBottomCenterOf(lower)) > REACH_SQUARED) continue;
            if (!closedOnly || !state.getValue(DoorBlock.OPEN)) return lower;
        }
        return null;
    }
}
