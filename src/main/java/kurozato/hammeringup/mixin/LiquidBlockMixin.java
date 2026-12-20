package kurozato.hammeringup.mixin;

import kurozato.hammeringup.capability.HammerStateHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows Netherite+ pot-mode players to stand on both source lava (Fluids.LAVA)
 * and flowing lava (Fluids.FLOWING_LAVA) at their exact fluid surface height.
 */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void hammeringup$lavaSurfaceCollision(
            BlockState state,
            BlockGetter level,
            BlockPos pos,
            CollisionContext context,
            CallbackInfoReturnable<VoxelShape> cir
    ) {
        FluidState fluid = state.getFluidState();
        if (!fluid.is(FluidTags.LAVA)) {
            return;
        }
        if (!(context instanceof EntityCollisionContext entityCtx)
                || !(entityCtx.getEntity() instanceof Player player)
                || !HammerStateHelper.canWalkOnLava(player)) {
            return;
        }

        // Only make the top lava surface solid so submerged players can still rise out
        if (level.getFluidState(pos.above()).is(FluidTags.LAVA)) {
            return;
        }

        float height = Mth.clamp(fluid.getOwnHeight(), 0.125F, 0.875F);
        VoxelShape surfaceShape = Block.box(0.0, 0.0, 0.0, 16.0, height * 16.0, 16.0);
        if (context.isAbove(surfaceShape, pos, true)) {
            cir.setReturnValue(surfaceShape);
        }
    }
}
