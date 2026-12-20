package kurozato.hammeringup.mixin;

import kurozato.hammeringup.capability.HammerStateHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Final
    public Options options;

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void hammeringup$consumeLockedHammerKeybinds(CallbackInfo ci) {
        if (this.player == null || !HammerStateHelper.isPotModeActive(this.player)) {
            return;
        }
        if (this.player.getInventory().selected == HammerStateHelper.HAMMER_SLOT_INDEX
                || HammerStateHelper.isHoldingHammer(this.player)) {
            while (this.options.keySwapOffhand.consumeClick()) {
                // Swallow F key offhand swap while slot 0 is selected
            }
            while (this.options.keyDrop.consumeClick()) {
                // Swallow Q key drop while slot 0 is selected
            }
        }
    }
}
