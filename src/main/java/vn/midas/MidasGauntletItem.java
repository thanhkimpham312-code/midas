package vn.midas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Unlimited-use golden touch. World mutations always happen on the server. */
public final class MidasGauntletItem extends Item {
    public MidasGauntletItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(stack))
            return InteractionResult.PASS;

        BlockPos target = findAirTarget(level, player, stack);
        if (target == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        ServerLevel server = (ServerLevel) level;
        if (!server.getBlockState(target).isAir()
                || !server.setBlock(target, Blocks.GOLD_BLOCK.defaultBlockState(), 3))
            return InteractionResult.FAIL;

        goldParticles(server, target.getX() + .5, target.getY() + .5, target.getZ() + .5);
        applyCooldown(player, stack, 8);
        return InteractionResult.SUCCESS;
    }

    private static BlockPos findAirTarget(Level level, Player player, ItemStack stack) {
        if (player.isShiftKeyDown() && !player.onGround()) {
            BlockPos below = player.blockPosition().below();
            if (isSafeAir(level, player, stack, below)) return below;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 looking = player.getLookAngle();
        for (double distance = 1.75; distance <= 4.5; distance += .25) {
            Vec3 point = eye.add(looking.scale(distance));
            BlockPos pos = BlockPos.containing(point.x, point.y, point.z);
            if (isSafeAir(level, player, stack, pos)) return pos;
        }
        return null;
    }

    private static boolean isSafeAir(Level level, Player player, ItemStack stack, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos)
                && level.getWorldBorder().isWithinBounds(pos)
                && level.getBlockState(pos).isAir()
                && !player.getBoundingBox().intersects(new AABB(pos))
                && level.mayInteract(player, pos)
                && player.mayUseItemAt(pos, Direction.UP, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();

        if (player == null || player.isSpectator() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), stack))
            return InteractionResult.PASS;
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;

        BlockState state = level.getBlockState(pos);
        if (!canTransmute(state, level, pos)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        ServerLevel server = (ServerLevel) level;
        if (!server.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), 3))
            return InteractionResult.FAIL;
        goldParticles(server, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
        applyCooldown(player, stack, 16);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        Level level = player.level();
        if (player.isSpectator() || !target.isAlive() || player.getCooldowns().isOnCooldown(stack))
            return InteractionResult.PASS;

        if (target instanceof Player otherPlayer
                && (otherPlayer.isCreative() || otherPlayer.isSpectator() || !player.canHarmPlayer(otherPlayer)))
            return InteractionResult.PASS;

        BlockPos pos = target.blockPosition();
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, player.getDirection(), stack))
            return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        ServerLevel server = (ServerLevel) level;
        BlockPos goldPos = findGoldenPosition(server, pos);
        boolean becameBlock = goldPos != null
                && server.setBlock(goldPos, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        if (!becameBlock) Block.popResource(server, pos.above(), new ItemStack(Blocks.GOLD_BLOCK));

        goldParticles(server, target.getX(), target.getY() + target.getBbHeight() * .5, target.getZ());
        if (target instanceof Player) target.kill(server);
        else target.discard();
        applyCooldown(player, stack, 30);
        return InteractionResult.SUCCESS;
    }

    private static BlockPos findGoldenPosition(ServerLevel server, BlockPos base) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos pos = base.above(dy);
            BlockState state = server.getBlockState(pos);
            if (!state.hasBlockEntity() && (state.isAir() || state.canBeReplaced()
                    || !state.getFluidState().isEmpty()))
                return pos;
        }
        return null;
    }

    private static boolean canTransmute(BlockState state, Level level, BlockPos pos) {
        if (state.isAir() || state.is(Blocks.GOLD_BLOCK) || state.hasBlockEntity()
                || !state.getFluidState().isEmpty()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0.0f && hardness <= 30.0f;
    }

    private static void applyCooldown(Player player, ItemStack stack, int ticks) {
        player.getCooldowns().addCooldown(stack, ticks);
    }

    private static void goldParticles(ServerLevel server, double x, double y, double z) {
        server.sendParticles(ParticleTypes.WAX_ON, x, y, z, 24, .45, .45, .45, .07);
    }
}
