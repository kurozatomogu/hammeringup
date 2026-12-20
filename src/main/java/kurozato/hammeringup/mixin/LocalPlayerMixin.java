package kurozato.hammeringup.mixin;

import kurozato.hammeringup.capability.HammerStateHelper;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void hammeringup$preventClientHammerDrop(boolean fullStack, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (HammerStateHelper.isPotModeActive(self)
                && (self.getInventory().selected == HammerStateHelper.HAMMER_SLOT_INDEX
                || HammerStateHelper.isHoldingHammer(self))) {
            cir.setReturnValue(false);
        }
    }
}
