package net.asian.civiliansmod.entity.goal;

import net.asian.civiliansmod.entity.NPCEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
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
    public boolean canStart() {
        return !openedDoors.isEmpty() || findDoorOnPath(npc, npc.getNavigation().getCurrentPath(), true) != null;
    }

    @Override
    public boolean shouldContinue() {
        return canStart();
    }

    @Override
    public boolean shouldRunEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        BlockPos pos = findDoorOnPath(npc, npc.getNavigation().getCurrentPath(), true);
        if (pos != null) {
            var state = npc.getEntityWorld().getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door && !state.get(DoorBlock.OPEN)) {
                door.setOpen(npc, npc.getEntityWorld(), state, pos, true);
                openedDoors.put(pos, door);
            }
        }

        openedDoors.entrySet().removeIf(entry -> closeWhenClear(entry.getKey(), entry.getValue()));
    }

    private boolean closeWhenClear(BlockPos pos, Block originalDoor) {
        var level = npc.getEntityWorld();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || door != originalDoor
                || !state.get(DoorBlock.OPEN) || state.get(DoorBlock.POWERED)) {
            return true;
        }

        Box doorway = new Box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 2, pos.getZ() + 1);
        if (!level.getEntitiesByClass(LivingEntity.class, doorway.expand(0.15, 0, 0.15),
                LivingEntity::isAlive).isEmpty()) {
            return false;
        }

        // Leave the door open when another civilian is about to cross it.
        for (NPCEntity other : level.getEntitiesByClass(NPCEntity.class, doorway.expand(1.25, 0.5, 1.25), LivingEntity::isAlive)) {
            if (pos.equals(findDoorOnPath(other, other.getNavigation().getCurrentPath(), false))) return false;
        }

        door.setOpen(npc, level, state, pos, false);
        return true;
    }

    private static BlockPos findDoorOnPath(NPCEntity civilian, Path path, boolean closedOnly) {
        if (civilian.isPaused() || civilian.isDowned() || path == null || path.isFinished()) return null;

        // Only operate on a door on the current route. The movement goal still owns the route.
        int next = path.getCurrentNodeIndex();
        for (int index = Math.max(0, next - 1); index < Math.min(next + 3, path.getLength()); index++) {
            BlockPos node = path.getNodePos(index);
            var state = civilian.getEntityWorld().getBlockState(node);
            if (!DoorBlock.canOpenByHand(state)) continue;

            BlockPos lower = state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? node.down() : node;
            if (civilian.squaredDistanceTo(Vec3d.ofBottomCenter(lower)) > REACH_SQUARED) continue;
            if (!closedOnly || !state.get(DoorBlock.OPEN)) return lower;
        }
        return null;
    }
}
