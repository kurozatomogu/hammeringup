package kurozato.hammeringup.mixin;

import kurozato.hammeringup.capability.HammerStateHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Shadow
    public abstract ItemStack getCarried();

    @Shadow
    public abstract void sendAllDataToRemote();

    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void hammeringup$preventHammerSlotClick(
            int slotId,
            int button,
            ClickType clickType,
            Player player,
            CallbackInfo ci
    ) {
        if (!HammerStateHelper.isPotModeActive(player)) {
            return;
        }

        boolean blocked = false;

        // Block hotbar key '1' swap with any slot
        if (clickType == ClickType.SWAP && button == HammerStateHelper.HAMMER_SLOT_INDEX) {
            blocked = true;
        }

        // Block any interaction targeting hotbar slot 0, feet armor slot (36), or any locked pot item
        if (!blocked && slotId >= 0 && slotId < this.slots.size()) {
            Slot slot = this.slots.get(slotId);
            if (slot.container == player.getInventory()
                    && (slot.getContainerSlot() == HammerStateHelper.HAMMER_SLOT_INDEX
                    || slot.getContainerSlot() == HammerStateHelper.POT_BOOTS_INVENTORY_SLOT)) {
                blocked = true;
            } else if (HammerStateHelper.isLockedPotItem(slot.getItem())) {
                blocked = true;
            }
        }

        // Block if cursor somehow carries a locked pot item
        if (!blocked && HammerStateHelper.isLockedPotItem(this.getCarried())) {
            blocked = true;
        }

        if (blocked) {
            if (!player.level().isClientSide) {
                this.sendAllDataToRemote();
            }
            ci.cancel();
        }
    }
}
