package vn.midas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Offhand accessory: right-click blocks, fluids, entities and empty air into gold. */
public final class MidasGauntletItem extends Item {
    public MidasGauntletItem(Properties properties) { super(properties); }

    private static boolean offhand(Player player, ItemStack stack) {
        return player.getOffhandItem().is(MidasMod.MIDAS_GAUNTLET)
                && stack.is(MidasMod.MIDAS_GAUNTLET) && !player.isSpectator();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.OFF_HAND) return InteractionResult.PASS;
        return transmuteAir(level, player, player.getOffhandItem());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getHand() != InteractionHand.OFF_HAND
                || context.getPlayer() == null) return InteractionResult.PASS;
        return transmuteBlock(context.getLevel(), context.getPlayer(),
                context.getItemInHand(), context.getClickedPos(), context.getClickedFace());
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
            net.minecraft.world.entity.LivingEntity target, InteractionHand hand) {
        if (hand != InteractionHand.OFF_HAND) return InteractionResult.PASS;
        return transmuteEntity(player.level(), player, stack, target);
    }

    public static InteractionResult transmuteBlock(Level level, Player player,
            ItemStack stack, BlockPos pos, Direction face) {
        if (!offhand(player, stack) || !canEdit(level, player, stack, pos, face))
            return InteractionResult.PASS;
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.GOLD_BLOCK)) return InteractionResult.SUCCESS;
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0)
            return InteractionResult.PASS; // Never replace indestructible/admin blocks.
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        ServerLevel server = (ServerLevel) level;
        // Slabs, carpets, stairs and thin blocks can overlap the feet when
        // replaced with a solid gold cube. Safely raise the player if needed.
        if (player.getBoundingBox().intersects(new AABB(pos))) {
            double rise = pos.getY() + 1.0 - player.getY();
            if (rise <= 0 || rise > 1.0 || !player.onGround()
                    || !server.noCollision(player, player.getBoundingBox().move(0, rise, 0)))
                return InteractionResult.FAIL;
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                sp.teleportTo(server, sp.getX(), sp.getY() + rise, sp.getZ(),
                        java.util.Set.of(), sp.getYRot(), sp.getXRot(), false);
                sp.setDeltaMovement(Vec3.ZERO);
                sp.fallDistance = 0.0f;
            }
        }
        // Preserve contents of chests/barrels/shulkers when transmuting containers.
        BlockEntity blockEntity = server.getBlockEntity(pos);
        if (blockEntity instanceof Container inventory)
            Containers.dropContents(server, pos, inventory);
        if (!server.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3))
            return InteractionResult.FAIL;
        goldParticles(server, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult transmuteEntity(Level level, Player player,
            ItemStack stack, Entity target) {
        if (!offhand(player, stack) || !target.isAlive() || target == player)
            return InteractionResult.PASS;
        if (target instanceof Player other
                && (other.isCreative() || other.isSpectator() || !player.canHarmPlayer(other)))
            return InteractionResult.PASS;
        BlockPos pos = target.blockPosition();
        if (!canEdit(level, player, stack, pos, player.getDirection()))
            return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        ServerLevel server = (ServerLevel) level;
        BlockPos goldPos = null;
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos candidate = pos.above(dy);
            BlockState existing = server.getBlockState(candidate);
            if (canEdit(server, player, stack, candidate, Direction.UP)
                    && (existing.isAir() || !existing.getFluidState().isEmpty()
                        || existing.canBeReplaced())
                    && !player.getBoundingBox().intersects(new AABB(candidate))) {
                goldPos = candidate;
                break;
            }
        }

        if (goldPos == null
                || !server.setBlock(goldPos, Blocks.GOLD_BLOCK.defaultBlockState(), 3))
            Block.popResource(server, pos.above(), new ItemStack(Blocks.GOLD_BLOCK));

        goldParticles(server, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ());
        if (target instanceof Player) target.kill(server);
        else target.discard();
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult transmuteAir(Level level, Player player, ItemStack stack) {
        if (!offhand(player, stack)) return InteractionResult.PASS;

        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(5.0));
        // Shape-independent voxel scanning lets the golden touch work even
        // when the ray clips through empty space WITHIN a thin/slab/stair
        // block. Stop at the first occupied voxel rather than transmuting
        // objects hidden behind walls.
        BlockPos last = null;
        for (double distance = 0.20; distance <= 5.0; distance += 0.10) {
            Vec3 point = eye.add(player.getLookAngle().scale(distance));
            BlockPos candidate = BlockPos.containing(point.x, point.y, point.z);
            if (candidate.equals(last)) continue;
            last = candidate;
            BlockState state = level.getBlockState(candidate);
            if (!state.isAir() || !level.getFluidState(candidate).isEmpty())
                return transmuteBlock(level, player, stack, candidate, player.getDirection());
        }
        // Fluids must also be targetable with the golden touch.
        HitResult rayHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        if (rayHit.getType() == HitResult.Type.BLOCK) {
            BlockHitResult hit = (BlockHitResult) rayHit;
            BlockPos pos = hit.getBlockPos();
            if (!level.getBlockState(pos).isAir())
                return transmuteBlock(level, player, stack, pos, hit.getDirection());
        }

        BlockPos target = null;
        if (player.isShiftKeyDown() && !player.onGround()) {
            BlockPos below = player.blockPosition().below();
            if (safeAir(level, player, stack, below)) target = below;
        }
        if (target == null) {
            for (double distance = 1.75; distance <= 5; distance += .25) {
                Vec3 point = eye.add(player.getLookAngle().scale(distance));
                BlockPos candidate = BlockPos.containing(point.x, point.y, point.z);
                if (safeAir(level, player, stack, candidate)) {
                    target = candidate;
                    break;
                }
            }
        }
        if (target == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ServerLevel server = (ServerLevel) level;
        if (!server.setBlock(target, Blocks.GOLD_BLOCK.defaultBlockState(), 3))
            return InteractionResult.FAIL;
        goldParticles(server, target.getX() + .5, target.getY() + .5, target.getZ() + .5);
        return InteractionResult.SUCCESS;
    }

    private static boolean safeAir(Level level, Player player,
            ItemStack stack, BlockPos pos) {
        return level.getBlockState(pos).isAir()
                && canEdit(level, player, stack, pos, Direction.UP)
                && !player.getBoundingBox().intersects(new AABB(pos));
    }

    private static boolean canEdit(Level level, Player player,
            ItemStack stack, BlockPos pos, Direction face) {
        return !level.isOutsideBuildHeight(pos)
                && level.getWorldBorder().isWithinBounds(pos)
                && level.mayInteract(player, pos)
                && player.mayUseItemAt(pos, face, stack);
    }

    private static void goldParticles(ServerLevel server, double x, double y, double z) {
        server.sendParticles(ParticleTypes.WAX_ON, x, y, z, 18, .30, .30, .30, .04);
    }
}
