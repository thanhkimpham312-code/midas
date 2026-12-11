package vn.midas;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Passive Midas offhand power: a 3-block wide golden trail on land,
 * a 3-block wide air bridge, and another golden platform while jumping.
 */
public final class MidasSkywalk {
    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>();
    private static final double MIN_MOVE_SQUARED = 0.0004;
    private static final double BRIDGE_LEAD = 0.85;

    private MidasSkywalk() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            LAST_POSITION.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) tick(player);
        });
    }

    private static void tick(ServerPlayer player) {
        Vec3 current = player.position();
        Vec3 previous = LAST_POSITION.put(player.getUUID(), current);
        ItemStack gauntlet = player.getOffhandItem();
        if (!gauntlet.is(MidasMod.MIDAS_GAUNTLET)
                || !player.isAlive() || player.isSpectator()
                || player.getAbilities().flying || player.isFallFlying()
                || player.isPassenger() || player.isSwimming()
                || player.isInWater() || player.isInLava())
            return;

        ServerLevel level = (ServerLevel) player.level();

        // As the player jumps, gold appears directly under the elevated feet,
        // which can be landed on and jumped from again to climb vertically.
        if (!player.onGround() && previous != null && current.y - previous.y > 0.02) {
            BlockPos underJump = player.blockPosition().below();
            if (current.y >= underJump.getY() + 1.04 && level.getBlockState(underJump).isAir()) {
                int axis = horizontalAxis(current, previous, player.getDirection().getStepX(),
                        player.getDirection().getStepZ());
                paintRow(level, player, gauntlet, underJump, axis);
                return;
            }
        }

        if (previous == null) return;
        double dx = current.x - previous.x;
        double dz = current.z - previous.z;
        double squared = dx * dx + dz * dz;
        if (squared < MIN_MOVE_SQUARED || squared > 4.0) return;

        // Feet at integer Y are standing on the block immediately beneath.
        int floorY = (int) Math.floor(current.y - .10);
        if (Math.abs(current.y - (floorY + 1.0)) > .30) return;

        double distance = Math.sqrt(squared);
        int axis = Math.abs(dx) >= Math.abs(dz) ? 0 : 1;
        BlockPos underFeet = BlockPos.containing(current.x, floorY, current.z);
        BlockPos inFront = BlockPos.containing(current.x + BRIDGE_LEAD * dx / distance,
                floorY, current.z + BRIDGE_LEAD * dz / distance);

        // Ground: convert existing safe terrain to gold. In the air: create it.
        // Each row is exactly 3 blocks wide, perpendicular to movement.
        paintRow(level, player, gauntlet, underFeet, axis);
        paintRow(level, player, gauntlet, inFront, axis);
    }

    /** axis=0 when moving primarily east/west, else axis=1 for north/south. */
    private static int horizontalAxis(Vec3 current, Vec3 previous, int faceX, int faceZ) {
        double dx = current.x - previous.x, dz = current.z - previous.z;
        if (dx * dx + dz * dz > MIN_MOVE_SQUARED)
            return Math.abs(dx) >= Math.abs(dz) ? 0 : 1;
        return Math.abs(faceX) >= Math.abs(faceZ) ? 0 : 1;
    }

    private static void paintRow(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos center, int axis) {
        for (int offset = -1; offset <= 1; offset++) {
            BlockPos pos = axis == 0 ? center.offset(0, 0, offset)
                                     : center.offset(offset, 0, 0);
            convert(level, player, gauntlet, pos);
        }
    }

    private static void convert(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, Direction.UP, gauntlet)) return;

        BlockState original = level.getBlockState(pos);
        if (original.is(Blocks.GOLD_BLOCK) || original.hasBlockEntity()) return;
        if (!original.isAir()) {
            // Never automatically destroy containers, unbreakable blocks,
            // or very tough construction; ordinary grass/stone/ore is allowed.
            if (original.getDestroySpeed(level, pos) < 0) return;
            if (!original.getFluidState().isEmpty() && !original.canBeReplaced()) return;
        }

        // Prevent placing solid gold inside the player's bounding box.
        if (player.getBoundingBox().intersects(new AABB(pos))) return;
        if (!level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3)) return;
        level.sendParticles(ParticleTypes.WAX_ON,
                pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5,
                3, .2, .08, .2, .01);
    }
}
