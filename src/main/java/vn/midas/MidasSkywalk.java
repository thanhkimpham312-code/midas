package vn.midas;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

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
 * Gold movement with the Midas gauntlet equipped in the offhand.
 *
 * Walking = three-wide gold road; jumping = rising gold platform;
 * sneak + forward at an exposed gold edge = one-block descent;
 * falling = emergency three-wide landing platform.
 */
public final class MidasSkywalk {
    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>();
    private static final Map<UUID, Long> LAST_STEP_TICK = new HashMap<>();
    private static final Map<ServerLevel, LinkedHashSet<BlockPos>> AUTO_BRIDGE = new WeakHashMap<>();

    private static final double MIN_MOVE_SQUARED = 0.0004;
    private static final double BRIDGE_LEAD = 0.85;
    private static final long STEP_INTERVAL_TICKS = 8;
    private static final int MAX_RECENT_BRIDGE_BLOCKS = 6000;

    private MidasSkywalk() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            LAST_POSITION.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
            LAST_STEP_TICK.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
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
                || player.isInWater() || player.isInLava()) return;

        ServerLevel level = (ServerLevel) player.level();
        if (previous == null) return;

        double dx = current.x - previous.x;
        double dz = current.z - previous.z;
        double dy = current.y - previous.y;
        double moveSq = dx * dx + dz * dz;
        int axis = dominantAxis(dx, dz, player.getDirection());
        BlockPos below = player.blockPosition().below();

        // A jumping player can repeatedly land on a new golden block and jump
        // again to ascend. Do not activate this on the crouch-descent path.
        if (!player.isShiftKeyDown() && !player.onGround() && dy > 0.02) {
            if (level.getBlockState(below).isAir()
                    && current.y >= below.getY() + 1.04) {
                paintRow(level, player, gauntlet, below, axis);
                return;
            }
        }

        // Emergency gold below the player during an accidental fall. Clearing
        // accumulated distance prevents fall damage when the new gold catches them.
        if (!player.onGround() && dy < -0.10 && !player.isShiftKeyDown()) {
            player.fallDistance = 0.0F;
            if (level.getBlockState(below).isAir()
                    && current.y >= below.getY() + 1.06)
                paintRow(level, player, gauntlet, below, axis);
            return;
        }

        if (moveSq < MIN_MOVE_SQUARED || moveSq > 4.0) return;

        // Use the actual block touched by the feet, not a presumed full
        // block at feetY - 1: slabs, stairs, carpets, farmland and snow
        // support the player at fractional Y levels.
        BlockPos underFeet = BlockPos.containing(current.x, current.y - 0.035, current.z);
        int floorY = underFeet.getY();

        if (player.onGround() && !raiseToGoldSurface(level, player, gauntlet, underFeet))
            return;

        Direction direction = directionFromMotion(dx, dz);

        // Sneaking at the edge of a GOLDEN bridge descends one block at a time.
        // Vanilla sneaking prevents crossing the edge, so move the player onto
        // the newly created lower step using a normal server-side teleport.
        if (player.isShiftKeyDown() && player.onGround()
                && tryDescend(level, player, gauntlet, underFeet, direction)) {
            LAST_POSITION.put(player.getUUID(), player.position());
            return;
        }

        // Ground and air horizontal trail: perpendicular rows, exactly 3 wide
        // where the world and the server's region rules permit placement.
        double distance = Math.sqrt(moveSq);
        BlockPos ahead = BlockPos.containing(
                current.x + BRIDGE_LEAD * dx / distance,
                floorY,
                current.z + BRIDGE_LEAD * dz / distance);
        paintRow(level, player, gauntlet, underFeet, axis);

        // While Shift is held, do not extend the same-height bridge in front:
        // that would block the downward stairway.
        if (!player.isShiftKeyDown()) paintRow(level, player, gauntlet, ahead, axis);
    }

    /**
     * A player standing on a half-height or thin block intersects the space
     * occupied by a FULL gold cube. Move them safely onto the future top
     * surface before replacing that support with gold.
     */
    private static boolean raiseToGoldSurface(ServerLevel level,
            ServerPlayer player, ItemStack gauntlet, BlockPos underFeet) {
        BlockState support = level.getBlockState(underFeet);
        if (support.isAir() || support.is(Blocks.GOLD_BLOCK)) return true;

        double rise = underFeet.getY() + 1.0 - player.getY();
        if (rise <= 0.025) return true; // Already standing at full cube height.
        if (rise > 1.0 || support.hasBlockEntity()
                || support.getDestroySpeed(level, underFeet) < 0
                || !mayEdit(level, player, gauntlet, underFeet)) return false;

        // Don't teleport the player into a ceiling or someone else's block.
        AABB destination = player.getBoundingBox().move(0, rise, 0);
        if (!level.noCollision(player, destination)) return false;

        player.teleportTo(level, player.getX(), player.getY() + rise, player.getZ(),
                Set.of(), player.getYRot(), player.getXRot(), false);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        LAST_POSITION.put(player.getUUID(), player.position());
        return true;
    }

    private static boolean tryDescend(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos oldFloor, Direction direction) {
        if (!level.getBlockState(oldFloor).is(Blocks.GOLD_BLOCK)) return false;
        long tick = level.getGameTime();
        long last = LAST_STEP_TICK.getOrDefault(player.getUUID(), -100L);
        if (tick - last < STEP_INTERVAL_TICKS) return false;

        BlockPos frontFloor = oldFloor.relative(direction);
        BlockState frontState = level.getBlockState(frontFloor);
        Set<BlockPos> recent = AUTO_BRIDGE.get(level);
        boolean autoGold = frontState.is(Blocks.GOLD_BLOCK)
                && recent != null && recent.contains(frontFloor);

        // Only step into real air or an air bridge made recently by this mod.
        // Never drill down through natural terrain, buildings or existing gold.
        if (!frontState.isAir() && !autoGold) return false;

        BlockPos newFloor = frontFloor.below();
        int axis = (direction == Direction.EAST || direction == Direction.WEST) ? 0 : 1;

        // The player needs two free vertical blocks at the landing position.
        if (!level.getBlockState(frontFloor.above()).isAir()) return false;
        if (!canPaint(level, player, gauntlet, newFloor)) return false;

        // Check player permissions before removing an automatically placed
        // bridge row. Never remove hand-placed or natural gold blocks.
        if (autoGold) {
            for (int offset = -1; offset <= 1; offset++) {
                BlockPos cut = axis == 0 ? frontFloor.offset(0, 0, offset)
                        : frontFloor.offset(offset, 0, 0);
                if (recent.contains(cut) && level.getBlockState(cut).is(Blocks.GOLD_BLOCK)
                        && mayEdit(level, player, gauntlet, cut)
                        && !player.getBoundingBox().intersects(new AABB(cut))) {
                    level.setBlock(cut, Blocks.AIR.defaultBlockState(), 3);
                    recent.remove(cut);
                }
            }
        }

        double targetX = frontFloor.getX() + .5;
        double targetY = frontFloor.getY();
        double targetZ = frontFloor.getZ() + .5;
        AABB destination = player.getBoundingBox().move(
                targetX - player.getX(), targetY - player.getY(),
                targetZ - player.getZ());

        if (!level.noCollision(player, destination)) return false;

        paintRow(level, player, gauntlet, newFloor, axis);
        if (!level.getBlockState(newFloor).is(Blocks.GOLD_BLOCK)) return false;

        player.teleportTo(level, targetX, targetY, targetZ,
                Set.of(), player.getYRot(), player.getXRot(), false);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        LAST_STEP_TICK.put(player.getUUID(), tick);
        level.sendParticles(ParticleTypes.WAX_ON,
                targetX, targetY + .1, targetZ, 18, .4, .1, .4, .02);
        return true;
    }

    private static Direction directionFromMotion(double dx, double dz) {
        if (Math.abs(dx) >= Math.abs(dz))
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static int dominantAxis(double dx, double dz, Direction fallback) {
        if (dx * dx + dz * dz > MIN_MOVE_SQUARED)
            return Math.abs(dx) >= Math.abs(dz) ? 0 : 1;
        return fallback == Direction.EAST || fallback == Direction.WEST ? 0 : 1;
    }

    private static void paintRow(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos center, int axis) {
        for (int offset = -1; offset <= 1; offset++) {
            BlockPos pos = axis == 0 ? center.offset(0, 0, offset)
                                     : center.offset(offset, 0, 0);
            convert(level, player, gauntlet, pos);
        }
    }

    private static boolean mayEdit(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos)
                && level.getWorldBorder().isWithinBounds(pos)
                && level.mayInteract(player, pos)
                && player.mayUseItemAt(pos, Direction.UP, gauntlet);
    }

    private static boolean canPaint(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos pos) {
        if (!mayEdit(level, player, gauntlet, pos)) return false;
        BlockState original = level.getBlockState(pos);
        if (original.hasBlockEntity()) return false;
        if (!original.isAir() && !original.is(Blocks.GOLD_BLOCK)) {
            if (original.getDestroySpeed(level, pos) < 0) return false;
            if (!original.getFluidState().isEmpty() && !original.canBeReplaced()) return false;
        }
        return !player.getBoundingBox().intersects(new AABB(pos));
    }

    private static void convert(ServerLevel level, ServerPlayer player,
            ItemStack gauntlet, BlockPos pos) {
        if (!canPaint(level, player, gauntlet, pos)) return;
        BlockState original = level.getBlockState(pos);
        if (original.is(Blocks.GOLD_BLOCK)) return;

        if (!level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3)) return;
        if (original.isAir()) {
            LinkedHashSet<BlockPos> recent =
                    AUTO_BRIDGE.computeIfAbsent(level, unused -> new LinkedHashSet<>());
            recent.add(pos.immutable());
            while (recent.size() > MAX_RECENT_BRIDGE_BLOCKS)
                recent.remove(recent.iterator().next());
        }
        level.sendParticles(ParticleTypes.WAX_ON,
                pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5,
                3, .2, .08, .2, .01);
    }
}
