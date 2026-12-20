package kurozato.hammeringup.event;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.config.HammeringupConfig;
import kurozato.hammeringup.data.HammerAdvancements;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Applies temporary pot-weight speed and jump penalties to ridden LivingEntity mounts
 * (horses, camels, pigs, striders, etc.) while leaving boats and minecarts unaffected.
 */
public final class MountWeightPenaltyHandler {
    private static final UUID POT_WEIGHT_SPEED_UUID = UUID.fromString("9c3b8e40-6d71-4a92-b5f0-31c8e2a41001");
    private static final UUID POT_WEIGHT_JUMP_UUID = UUID.fromString("9c3b8e40-6d71-4a92-b5f0-31c8e2a41002");

    private MountWeightPenaltyHandler() {
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        if (event.isMounting()
                && event.getEntityMounting() instanceof Player player
                && event.getEntityBeingMounted() instanceof AbstractMinecart
                && HammerStateHelper.isPotModeActive(player)) {
            HammerAdvancements.grant(player, HammerAdvancements.MINECART_RIDE);
            return;
        }
        if (!(event.getEntityBeingMounted() instanceof LivingEntity mount)) {
            return;
        }

        if (event.isDismounting()) {
            // Keep penalty if another pot-mode player is still riding this mount (e.g. camel)
            if (!hasPotModePassenger(mount, event.getEntityMounting())) {
                removeWeightPenalty(mount);
            }
        } else if (event.isMounting() && event.getEntityMounting() instanceof Player player) {
            if (HammerStateHelper.isPotModeActive(player)) {
                applyWeightPenalty(mount);
                HammerAdvancements.grant(player, HammerAdvancements.HEAVY_MOUNT);
            } else if (!hasPotModePassenger(mount, player)) {
                removeWeightPenalty(mount);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        if (player.getVehicle() instanceof LivingEntity mount) {
            if (HammerStateHelper.isPotModeActive(player)) {
                applyWeightPenalty(mount);
            } else if (!hasPotModePassenger(mount, player)) {
                removeWeightPenalty(mount);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player.getVehicle() instanceof LivingEntity mount && !hasPotModePassenger(mount, player)) {
            removeWeightPenalty(mount);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player
                && !player.level().isClientSide
                && player.getVehicle() instanceof LivingEntity mount
                && !hasPotModePassenger(mount, player)) {
            removeWeightPenalty(mount);
        }
    }

    public static boolean hasPotModePassenger(LivingEntity mount, @Nullable Entity excluding) {
        for (Entity passenger : mount.getPassengers()) {
            if (passenger != excluding && passenger instanceof Player rider && HammerStateHelper.isPotModeActive(rider)) {
                return true;
            }
        }
        return false;
    }

    public static void applyWeightPenalty(LivingEntity mount) {
        double speedAmount = HammeringupConfig.MOUNT_SPEED_MULTIPLIER.get() - 1.0;
        double jumpAmount = HammeringupConfig.MOUNT_JUMP_MULTIPLIER.get() - 1.0;

        applyTransientModifier(mount.getAttribute(Attributes.MOVEMENT_SPEED), POT_WEIGHT_SPEED_UUID,
                "HammeringUp pot weight speed penalty", speedAmount);
        applyTransientModifier(mount.getAttribute(Attributes.JUMP_STRENGTH), POT_WEIGHT_JUMP_UUID,
                "HammeringUp pot weight jump penalty", jumpAmount);
    }

    public static void removeWeightPenalty(LivingEntity mount) {
        removeModifier(mount.getAttribute(Attributes.MOVEMENT_SPEED), POT_WEIGHT_SPEED_UUID);
        removeModifier(mount.getAttribute(Attributes.JUMP_STRENGTH), POT_WEIGHT_JUMP_UUID);
    }

    private static void applyTransientModifier(AttributeInstance attr, UUID uuid, String name, double amount) {
        if (attr == null) {
            return;
        }
        AttributeModifier existing = attr.getModifier(uuid);
        if (existing != null) {
            if (Math.abs(existing.getAmount() - amount) < 1.0e-4) {
                return;
            }
            attr.removeModifier(uuid);
        }
        attr.addTransientModifier(new AttributeModifier(uuid, name, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void removeModifier(AttributeInstance attr, UUID uuid) {
        if (attr != null && attr.getModifier(uuid) != null) {
            attr.removeModifier(uuid);
        }
    }
}
