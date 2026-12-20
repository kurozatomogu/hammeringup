package kurozato.hammeringup.mixin;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.IBoatPaddleControl;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Boat.class)
public abstract class BoatMixin implements IBoatPaddleControl {
    @Shadow
    private boolean inputLeft;

    @Shadow
    private boolean inputRight;

    @Shadow
    private boolean inputUp;

    @Shadow
    private boolean inputDown;

    @Shadow
    private float deltaRotation;

    @Shadow
    private Boat.Status status;

    @Shadow
    @Nullable
    public abstract LivingEntity getControllingPassenger();

    @Inject(method = "setInput", at = @At("HEAD"), cancellable = true)
    private void hammeringup$disableVanillaBoatInput(
            boolean left,
            boolean right,
            boolean up,
            boolean down,
            CallbackInfo ci
    ) {
        if (this.getControllingPassenger() instanceof Player player
                && HammerStateHelper.isPotModeActive(player)) {
            this.inputLeft = false;
            this.inputRight = false;
            this.inputUp = false;
            this.inputDown = false;
            ci.cancel();
        }
    }

    @Inject(method = "clampRotation", at = @At("HEAD"), cancellable = true)
    private void hammeringup$unlockBoatCameraRotation(Entity entityToUpdate, CallbackInfo ci) {
        if (entityToUpdate instanceof Player player && HammerStateHelper.isPotModeActive(player)) {
            ci.cancel();
        }
    }

    @Override
    public void hammeringup$addPaddleYaw(float yawDelta) {
        this.deltaRotation = Mth.clamp(this.deltaRotation + yawDelta, -7.5F, 7.5F);
    }

    @Override
    public boolean hammeringup$isSubmerged() {
        return this.status == Boat.Status.UNDER_WATER || this.status == Boat.Status.UNDER_FLOWING_WATER;
    }
}
