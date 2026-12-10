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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Passive Midas power when holding the gauntlet:
 * - Jumping creates a gold platform under the feet once there is room.
 * - Walking off an edge creates a gold bridge in front of the feet.
 */
public final class MidasSkywalk {
    private static final double MIN_HORIZONTAL_STEP_SQUARED = 0.0004;
    private static final double BRIDGE_LEAD = 0.82;
    private static final Map<UUID, Vec3> LAST_POSITION = new HashMap<>();

    private MidasSkywalk() { }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            LAST_POSITION.keySet().removeIf(uuid -> server.getPlayerList().getPlayer(uuid) == null);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tickPlayer(player);
            }
        });
    }

    private static void tickPlayer(ServerPlayer player) {
        Vec3 current = player.position();
        Vec3 previous = LAST_POSITION.put(player.getUUID(), current);
        ItemStack gauntlet = heldGauntlet(player);
        if (gauntlet.isEmpty() || !player.isAlive() || player.isSpectator()
                || player.getAbilities().flying || player.isFallFlying()
                || player.isPassenger() || player.isSwimming()
                || player.isInWater() || player.isInLava()) {
            return;
        }

        ServerLevel level = (ServerLevel) player.level();

        if (!player.onGround() && previous != null && current.y - previous.y > 0.02) {
            BlockPos below = player.blockPosition().below();
            if (current.y >= below.getY() + 1.04
                    && placeGold(level, player, gauntlet, below)) {
                return;
            }
        }

        if (previous == null) return;
        double dx = current.x - previous.x;
        double dz = current.z - previous.z;
        double horizontalStepSq = dx * dx + dz * dz;
        if (horizontalStepSq < MIN_HORIZONTAL_STEP_SQUARED
                || horizontalStepSq > 4.0) return;

        int floorY = (int) Math.round(current.y) - 1;
        if (Math.abs(current.y - (floorY + 1)) > 0.24) return;

        double distance = Math.sqrt(horizontalStepSq);
        double aheadX = current.x + BRIDGE_LEAD * dx / distance;
        double aheadZ = current.z + BRIDGE_LEAD * dz / distance;
        BlockPos bridge = BlockPos.containing(aheadX, floorY, aheadZ);
        placeGold(level, player, gauntlet, bridge);
    }

    private static ItemStack heldGauntlet(ServerPlayer player) {
        if (player.getMainHandItem().is(MidasMod.MIDAS_GAUNTLET)) return player.getMainHandItem();
        if (player.getOffhandItem().is(MidasMod.MIDAS_GAUNTLET)) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    private static boolean placeGold(ServerLevel level, ServerPlayer player, ItemStack gauntlet, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.getBlockState(pos).isAir()
                || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, Direction.UP, gauntlet)) return false;

        if (player.getBoundingBox().minY < pos.getY() + 1.0 - 0.001
                && player.getBoundingBox().intersects(new AABB(pos))) return false;

        if (!level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3)) return false;
        level.sendParticles(ParticleTypes.WAX_ON,
                pos.getX() + .5, pos.getY() + 1.0, pos.getZ() + .5,
                8, .25, .12, .25, .015);
        return true;
    }
}
