package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.TwistingVinesBlock;
import net.minecraft.world.level.block.TwistingVinesPlantBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WeepingVinesBlock;
import net.minecraft.world.level.block.WeepingVinesPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HammerCollision {
    private static final double ANCHOR_SOLID_CHECK_HALF_SIZE = 0.18;
    private static final int MAX_FLUID_SURFACE_SCAN_UP = 6;

    private HammerCollision() {
    }

    public record HitInfo(Vec3 position, Vec3 normal, BlockPos blockPos, HammerState.SurfaceType surfaceType) {
    }

    @Nullable
    public static HitInfo detectContact(
            Player player,
            Vec3 pivot,
            Vec3 desiredTip,
            @Nullable Vec3 prevTipPos,
            boolean includeWater,
            boolean includeLava,
            double extraGripRadius
    ) {
        Level level = player.level();
        boolean includeFluids = includeWater || includeLava;

        // 1. Primary shaft raycast from shoulder pivot to desired tip
        BlockHitResult shaftHit = clip(level, player, pivot, desiredTip, includeFluids);
        if (shaftHit.getType() == HitResult.Type.BLOCK) {
            HitInfo info = fromBlockHit(level, shaftHit, pivot, includeWater, includeLava);
            if (info != null) {
                return info;
            }
        }

        // 2. Sweep raycast from previous tick's tip to desired tip
        if (prevTipPos != null && prevTipPos.distanceToSqr(desiredTip) > 1.0e-5
                && prevTipPos.distanceToSqr(desiredTip) < 36.0) {
            BlockHitResult sweepHit = clip(level, player, prevTipPos, desiredTip, includeFluids);
            if (sweepHit.getType() == HitResult.Type.BLOCK) {
                HitInfo info = fromBlockHit(level, sweepHit, pivot, includeWater, includeLava);
                if (info != null) {
                    return info;
                }
            }
        }

        // 3. Direct fluid surface checks at tip
        if (includeWater && isWaterAt(level, desiredTip)) {
            HitInfo surface = snapToFluidSurface(level, BlockPos.containing(desiredTip), desiredTip, pivot, FluidTags.WATER, HammerState.SurfaceType.WATER);
            if (surface != null) {
                return surface;
            }
        }
        if (includeLava && isLavaAt(level, desiredTip)) {
            HitInfo surface = snapToFluidSurface(level, BlockPos.containing(desiredTip), desiredTip, pivot, FluidTags.LAVA, HammerState.SurfaceType.LAVA);
            if (surface != null) {
                return surface;
            }
        }

        // 4. Tip micro-box hook assist around desiredTip for solid blocks
        double hookRadius = HammeringupConfig.TIP_HOOK_RADIUS.get() + extraGripRadius;
        if (hasSolidNear(level, player, desiredTip, hookRadius)) {
            HitInfo probed = probeSurfaceAroundTip(level, player, desiredTip, hookRadius, pivot);
            if (probed != null) {
                return probed;
            }
            return new HitInfo(desiredTip, new Vec3(0.0, 1.0, 0.0), BlockPos.containing(desiredTip), HammerState.SurfaceType.SOLID);
        }

        return null;
    }

    public static BlockHitResult clipBlock(Level level, Player player, Vec3 from, Vec3 to) {
        return clip(level, player, from, to, false);
    }

    public static BlockHitResult clip(Level level, Player player, Vec3 from, Vec3 to, boolean includeFluids) {
        return level.clip(new ClipContext(
                from,
                to,
                ClipContext.Block.COLLIDER,
                includeFluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE,
                player
        ));
    }

    public static boolean hasSolidNear(Level level, Player player, Vec3 pos, double halfSize) {
        AABB box = new AABB(
                pos.x - halfSize, pos.y - halfSize, pos.z - halfSize,
                pos.x + halfSize, pos.y + halfSize, pos.z + halfSize
        );
        return !level.noCollision(player, box);
    }

    public static boolean isWaterAt(Level level, Vec3 pos) {
        return level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
    }

    public static boolean isLavaAt(Level level, Vec3 pos) {
        return level.getFluidState(BlockPos.containing(pos)).is(FluidTags.LAVA);
    }

    public static boolean isWaterNear(Level level, Vec3 pos) {
        return isWaterAt(level, pos)
                || isWaterAt(level, pos.add(0.0, -0.25, 0.0))
                || isWaterAt(level, pos.add(0.0, -0.05, 0.0));
    }

    public static boolean isLavaNear(Level level, Vec3 pos) {
        return isLavaAt(level, pos)
                || isLavaAt(level, pos.add(0.0, -0.25, 0.0))
                || isLavaAt(level, pos.add(0.0, -0.05, 0.0));
    }

    public static boolean isHammerLatchableClimbable(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof ScaffoldingBlock) {
            return false;
        }
        return block instanceof LadderBlock
                || block instanceof VineBlock
                || block instanceof TwistingVinesBlock
                || block instanceof TwistingVinesPlantBlock
                || block instanceof WeepingVinesBlock
                || block instanceof WeepingVinesPlantBlock
                || block instanceof CaveVinesBlock
                || block instanceof CaveVinesPlantBlock
                || state.is(BlockTags.CLIMBABLE);
    }

    @Nullable
    public static HitInfo detectClimbableContact(
            Level level,
            Vec3 pivot,
            Vec3 desiredTip,
            @Nullable Vec3 prevTipPos
    ) {
        // 1. Check desiredTip directly
        HitInfo direct = checkClimbablePoint(level, desiredTip);
        if (direct != null) {
            return direct;
        }

        // 2. Check sweep segment from previous tip to desiredTip
        if (prevTipPos != null && prevTipPos.distanceToSqr(desiredTip) > 1.0e-5
                && prevTipPos.distanceToSqr(desiredTip) < 36.0) {
            for (double t : new double[]{0.33, 0.66}) {
                HitInfo sweep = checkClimbablePoint(level, prevTipPos.lerp(desiredTip, t));
                if (sweep != null) {
                    return sweep;
                }
            }
        }

        // 3. Check outer half of the hammer shaft
        for (double t : new double[]{0.65, 0.85}) {
            HitInfo shaft = checkClimbablePoint(level, pivot.lerp(desiredTip, t));
            if (shaft != null) {
                return shaft;
            }
        }

        return null;
    }

    @Nullable
    private static HitInfo checkClimbablePoint(Level level, Vec3 point) {
        BlockPos bp = BlockPos.containing(point);
        if (isHammerLatchableClimbable(level.getBlockState(bp))) {
            return new HitInfo(Vec3.atCenterOf(bp), new Vec3(0.0, 1.0, 0.0), bp, HammerState.SurfaceType.CLIMBABLE);
        }
        return null;
    }

    public static boolean isAnchorStillValid(
            Level level,
            Player player,
            Vec3 anchorPos,
            HammerState.SurfaceType surfaceType,
            boolean includeWater,
            boolean includeLava
    ) {
        return switch (surfaceType) {
            case VOID -> true;
            case CLIMBABLE -> isHammerLatchableClimbable(level.getBlockState(BlockPos.containing(anchorPos)));
            case WATER -> includeWater && isWaterNear(level, anchorPos);
            case LAVA -> includeLava && isLavaNear(level, anchorPos);
            case SOLID -> hasSolidNear(level, player, anchorPos, ANCHOR_SOLID_CHECK_HALF_SIZE);
        };
    }

    @Nullable
    private static HitInfo snapToFluidSurface(
            Level level,
            BlockPos hitPos,
            Vec3 rawPos,
            Vec3 pivot,
            TagKey<Fluid> fluidTag,
            HammerState.SurfaceType surfaceType
    ) {
        BlockPos topPos = hitPos;
        for (int i = 0; i < MAX_FLUID_SURFACE_SCAN_UP; i++) {
            BlockPos above = topPos.above();
            if (level.getFluidState(above).is(fluidTag)) {
                topPos = above;
            } else {
                break;
            }
        }

        FluidState fluid = level.getFluidState(topPos);
        if (!fluid.is(fluidTag)) {
            return null;
        }

        double surfaceY = topPos.getY() + fluid.getHeight(level, topPos);
        if (pivot.y < surfaceY - 0.15) {
            return null;
        }

        Vec3 surfacePos = new Vec3(rawPos.x, surfaceY, rawPos.z);
        return new HitInfo(surfacePos, new Vec3(0.0, 1.0, 0.0), topPos, surfaceType);
    }

    @Nullable
    private static HitInfo probeSurfaceAroundTip(Level level, Player player, Vec3 tip, double radius, Vec3 pivot) {
        Direction[] order = {
                Direction.DOWN,
                Direction.NORTH,
                Direction.SOUTH,
                Direction.EAST,
                Direction.WEST,
                Direction.UP
        };
        double probeDist = radius + 0.08;
        for (Direction dir : order) {
            Vec3 end = tip.add(dir.getStepX() * probeDist, dir.getStepY() * probeDist, dir.getStepZ() * probeDist);
            BlockHitResult hit = clipBlock(level, player, tip, end);
            if (hit.getType() == HitResult.Type.BLOCK) {
                return fromBlockHit(level, hit, pivot, false, false);
            }
        }
        return null;
    }

    @Nullable
    private static HitInfo fromBlockHit(
            Level level,
            BlockHitResult hit,
            Vec3 pivot,
            boolean includeWater,
            boolean includeLava
    ) {
        BlockPos pos = hit.getBlockPos();
        boolean emptyCollider = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        if (emptyCollider) {
            FluidState fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER)) {
                return includeWater
                        ? snapToFluidSurface(level, pos, hit.getLocation(), pivot, FluidTags.WATER, HammerState.SurfaceType.WATER)
                        : null;
            }
            if (fluid.is(FluidTags.LAVA)) {
                return includeLava
                        ? snapToFluidSurface(level, pos, hit.getLocation(), pivot, FluidTags.LAVA, HammerState.SurfaceType.LAVA)
                        : null;
            }
            return null;
        }

        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        return new HitInfo(hit.getLocation(), normal, pos, HammerState.SurfaceType.SOLID);
    }
}
