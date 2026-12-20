package kurozato.hammeringup.capability;

import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.data.HammerTier;
import kurozato.hammeringup.item.HammerItem;
import kurozato.hammeringup.item.ModItems;
import kurozato.hammeringup.network.NetworkHandler;
import kurozato.hammeringup.network.S2CHammerStateSyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public final class HammerStateHelper {
    public static final int HAMMER_SLOT_INDEX = 0;
    public static final int POT_BOOTS_ARMOR_INDEX = EquipmentSlot.FEET.getIndex();
    public static final int POT_BOOTS_INVENTORY_SLOT = 36 + POT_BOOTS_ARMOR_INDEX;

    private HammerStateHelper() {
    }

    public static Optional<HammerState> getState(Player player) {
        return player.getCapability(HammerCapabilityProvider.CAPABILITY).map(IHammerCapability::getState);
    }

    @Nullable
    public static HammerState getStateOrNull(Player player) {
        return player.getCapability(HammerCapabilityProvider.CAPABILITY)
                .map(IHammerCapability::getState)
                .orElse(null);
    }

    public static boolean isHammer(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.HAMMER.get());
    }

    public static boolean isPotBoots(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.POT_BOOTS.get());
    }

    public static boolean isLockedPotItem(ItemStack stack) {
        return isHammer(stack) || isPotBoots(stack);
    }

    public static boolean isPotModeActive(Player player) {
        if (player == null || player.isCreative() || player.isSpectator()) {
            return false;
        }
        HammerState state = getStateOrNull(player);
        return state == null || state.isPotModeEnabled();
    }

    public static boolean isPotModeActive(Player player, HammerState state) {
        return player != null && !player.isCreative() && !player.isSpectator() && state.isPotModeEnabled();
    }

    public static boolean isHoldingHammer(Player player) {
        if (player == null) {
            return false;
        }
        return player.getInventory().selected == HAMMER_SLOT_INDEX && isHammer(player.getMainHandItem());
    }

    public static HammerTier getTier(Player player) {
        HammerState state = getStateOrNull(player);
        return state != null ? state.getTier() : HammerTier.STONE;
    }

    public static boolean canWalkOnLava(Player player) {
        if (!isPotModeActive(player) || player.isPassenger()) {
            return false;
        }
        return getTier(player).canWalkOnLava();
    }

    public static void syncHammerStackTier(Player player, HammerTier tier) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        Inventory inv = player.getInventory();
        boolean dirty = false;

        ItemStack slotZero = inv.items.get(HAMMER_SLOT_INDEX);
        if (isHammer(slotZero) && HammerItem.getTier(slotZero) != tier) {
            HammerItem.setTier(slotZero, tier);
            dirty = true;
        }

        ItemStack feet = inv.armor.get(POT_BOOTS_ARMOR_INDEX);
        if (isPotBoots(feet) && HammerItem.getTier(feet) != tier) {
            HammerItem.setTier(feet, tier);
            dirty = true;
        }

        if (dirty) {
            inv.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
    }

    public static void ensurePotEquipment(Player player) {
        ensureHammerInSlotZero(player);
        ensurePotBootsEquipped(player);
    }

    /**
     * Ensures the hammer item occupies hotbar slot 0 with current tier NBT and removes duplicates.
     */
    public static void ensureHammerInSlotZero(Player player) {
        if (player == null || player.level().isClientSide || player.isSpectator()) {
            return;
        }

        Inventory inv = player.getInventory();

        for (int i = 0; i < inv.items.size(); i++) {
            if (i != HAMMER_SLOT_INDEX && isHammer(inv.items.get(i))) {
                inv.items.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (isHammer(inv.offhand.get(i))) {
                inv.offhand.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < inv.armor.size(); i++) {
            if (isHammer(inv.armor.get(i))) {
                inv.armor.set(i, ItemStack.EMPTY);
            }
        }
        if (isHammer(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }

        HammerTier currentTier = getTier(player);
        ItemStack slotZero = inv.items.get(HAMMER_SLOT_INDEX);
        if (!isHammer(slotZero)) {
            ItemStack freshHammer = new ItemStack(ModItems.HAMMER.get());
            HammerItem.setTier(freshHammer, currentTier);
            if (!slotZero.isEmpty()) {
                ItemStack displaced = slotZero.copy();
                inv.items.set(HAMMER_SLOT_INDEX, freshHammer);
                if (!inv.add(displaced)) {
                    player.drop(displaced, false);
                }
            } else {
                inv.items.set(HAMMER_SLOT_INDEX, freshHammer);
            }
            inv.setChanged();
            player.inventoryMenu.broadcastChanges();
        } else {
            boolean dirty = false;
            if (slotZero.getCount() != 1) {
                slotZero.setCount(1);
                dirty = true;
            }
            if (HammerItem.getTier(slotZero) != currentTier) {
                HammerItem.setTier(slotZero, currentTier);
                dirty = true;
            }
            if (dirty) {
                inv.setChanged();
                player.inventoryMenu.broadcastChanges();
            }
        }
    }

    /**
     * Ensures Pot Boots occupy the FEET armor slot with current tier NBT and removes duplicates.
     */
    public static void ensurePotBootsEquipped(Player player) {
        if (player == null || player.level().isClientSide || player.isSpectator()) {
            return;
        }

        Inventory inv = player.getInventory();

        for (int i = 0; i < inv.items.size(); i++) {
            if (isPotBoots(inv.items.get(i))) {
                inv.items.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (isPotBoots(inv.offhand.get(i))) {
                inv.offhand.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < inv.armor.size(); i++) {
            if (i != POT_BOOTS_ARMOR_INDEX && isPotBoots(inv.armor.get(i))) {
                inv.armor.set(i, ItemStack.EMPTY);
            }
        }
        if (isPotBoots(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }

        HammerTier currentTier = getTier(player);
        ItemStack feet = inv.armor.get(POT_BOOTS_ARMOR_INDEX);
        if (!isPotBoots(feet)) {
            ItemStack freshBoots = new ItemStack(ModItems.POT_BOOTS.get());
            HammerItem.setTier(freshBoots, currentTier);
            if (!feet.isEmpty()) {
                ItemStack displaced = feet.copy();
                inv.armor.set(POT_BOOTS_ARMOR_INDEX, freshBoots);
                if (!inv.add(displaced)) {
                    player.drop(displaced, false);
                }
            } else {
                inv.armor.set(POT_BOOTS_ARMOR_INDEX, freshBoots);
            }
            inv.setChanged();
            player.inventoryMenu.broadcastChanges();
        } else {
            boolean dirty = false;
            if (feet.getCount() != 1) {
                feet.setCount(1);
                dirty = true;
            }
            if (HammerItem.getTier(feet) != currentTier) {
                HammerItem.setTier(feet, currentTier);
                dirty = true;
            }
            if (dirty) {
                inv.setChanged();
                player.inventoryMenu.broadcastChanges();
            }
        }
    }

    public static void syncToClient(ServerPlayer player, boolean forceSnap) {
        HammerState state = getStateOrNull(player);
        if (state == null) {
            return;
        }
        S2CHammerStateSyncPacket packet = S2CHammerStateSyncPacket.fromState(player.getId(), state, forceSnap);
        NetworkHandler.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    public static void syncToPlayer(ServerPlayer target, ServerPlayer receiver, boolean forceSnap) {
        HammerState state = getStateOrNull(target);
        if (state == null) {
            return;
        }
        S2CHammerStateSyncPacket packet = S2CHammerStateSyncPacket.fromState(target.getId(), state, forceSnap);
        NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver), packet);
    }
}
