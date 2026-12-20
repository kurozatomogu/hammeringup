package kurozato.hammeringup.mixin;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerState;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Shadow
    private boolean clientIsFloating;

    @Shadow
    private int aboveGroundTickCount;

    @Shadow
    private boolean clientVehicleIsFloating;

    @Shadow
    private int aboveGroundVehicleTickCount;

    @Inject(method = "tick", at = @At("HEAD"))
    private void hammeringup$preventFalseFloatingKick(CallbackInfo ci) {
        if (this.player == null) {
            return;
        }
        HammerState state = HammerStateHelper.getStateOrNull(this.player);
        if (state == null || !HammerStateHelper.isPotModeActive(this.player, state)) {
            return;
        }
        if (HammerStateHelper.isHoldingHammer(this.player) || state.isGrounded()) {
            this.clientIsFloating = false;
            this.aboveGroundTickCount = 0;
            if (this.player.isPassenger()) {
                this.clientVehicleIsFloating = false;
                this.aboveGroundVehicleTickCount = 0;
            }
        }
    }

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void hammeringup$preventHammerDropAndOffhandSwap(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!HammerStateHelper.isPotModeActive(this.player)) {
            return;
        }

        ServerboundPlayerActionPacket.Action action = packet.getAction();
        boolean isSlotZeroSelected = this.player.getInventory().selected == HammerStateHelper.HAMMER_SLOT_INDEX
                || HammerStateHelper.isHoldingHammer(this.player);

        if (action == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
            if (isSlotZeroSelected || HammerStateHelper.isHammer(this.player.getOffhandItem())) {
                this.player.inventoryMenu.sendAllDataToRemote();
                ci.cancel();
            }
        } else if (action == ServerboundPlayerActionPacket.Action.DROP_ITEM
                || action == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) {
            if (isSlotZeroSelected) {
                this.player.inventoryMenu.sendAllDataToRemote();
                ci.cancel();
            }
        }
    }
}
