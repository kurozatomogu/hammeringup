package kurozato.hammeringup.event;

import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.config.HammeringupConfig;
import kurozato.hammeringup.data.HammerAdvancements;
import kurozato.hammeringup.data.HammerCollision;
import kurozato.hammeringup.data.HammerCombat;
import kurozato.hammeringup.data.HammerItemPickup;
import kurozato.hammeringup.data.HammerParticleHelper;
import kurozato.hammeringup.data.HammerSimulation;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HammerGameplayEvents {
    private static final double BIG_FALL_THRESHOLD = 20.0;
    private static final double HIGH_ALTITUDE_Y = 160.0;
    private static final double END_VOID_Y_THRESHOLD = 15.0;
    private static final Map<Integer, Double> BOAT_PEAK_AIR_Y = new HashMap<>();
    private static final Map<UUID, Double> PLAYER_PEAK_AIR_Y = new HashMap<>();

    private HammerGameplayEvents() {
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (HammerStateHelper.isPotModeActive(player)) {
            HammerStateHelper.ensurePotEquipment(player);
        }
        unlockModRecipes(player);
        HammerAdvancements.grant(player, HammerAdvancements.ROOT);
        HammerAdvancements.grantTierProgress(player, HammerStateHelper.getTier(player));
        // Display blessing message on every world join (singleplayer & multiplayer)
        player.sendSystemMessage(Component.translatable("message.hammeringup.blessing"));
        HammerStateHelper.syncToClient(player, true);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (HammerStateHelper.isPotModeActive(player)) {
            HammerStateHelper.ensurePotEquipment(player);
        }
        unlockModRecipes(player);
        HammerStateHelper.syncToClient(player, true);
    }

    private static void unlockModRecipes(ServerPlayer player) {
        List<Recipe<?>> toUnlock = player.server.getRecipeManager().getRecipes().stream()
                .filter(recipe -> Hammeringup.MODID.equals(recipe.getId().getNamespace()))
                .filter(recipe -> !player.getRecipeBook().contains(recipe))
                .toList();
        if (!toUnlock.isEmpty()) {
            player.awardRecipes(toUnlock);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        PLAYER_PEAK_AIR_Y.remove(player.getUUID());
        if (player.getVehicle() instanceof Boat boat && boat.getPassengers().size() <= 1) {
            BOAT_PEAK_AIR_Y.remove(boat.getId());
        }
        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state != null) {
            state.clearAnchor();
            HammerItemPickup.releaseAll(player.level(), player, state);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PLAYER_PEAK_AIR_Y.remove(player.getUUID());
            if (player.getVehicle() instanceof Boat boat && boat.getPassengers().size() <= 1) {
                BOAT_PEAK_AIR_Y.remove(boat.getId());
            }
            HammerState state = HammerStateHelper.getStateOrNull(player);
            if (state != null) {
                state.clearAnchor();
                state.setExtending(false);
                state.setRetracting(false);
                HammerItemPickup.releaseAll(player.level(), player, state);
            }
            if (HammerStateHelper.isPotModeActive(player)) {
                HammerStateHelper.ensurePotEquipment(player);
            }
            HammerStateHelper.syncToClient(player, true);
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getLevel().isClientSide || !event.isDismounting()) {
            return;
        }
        if (event.getEntityBeingMounted() instanceof Boat boat) {
            boolean anotherPassengerRemains = false;
            for (Entity passenger : boat.getPassengers()) {
                if (passenger != event.getEntityMounting()) {
                    anotherPassengerRemains = true;
                    break;
                }
            }
            if (!anotherPassengerRemains) {
                BOAT_PEAK_AIR_Y.remove(boat.getId());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BOAT_PEAK_AIR_Y.clear();
        PLAYER_PEAK_AIR_Y.clear();
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            PLAYER_PEAK_AIR_Y.remove(player.getUUID());
            if (player.getVehicle() instanceof Boat boat && boat.getPassengers().size() <= 1) {
                BOAT_PEAK_AIR_Y.remove(boat.getId());
            }
            HammerState state = HammerStateHelper.getStateOrNull(player);
            if (state != null) {
                state.clearAnchor();
                state.setExtending(false);
                state.setRetracting(false);
                HammerItemPickup.releaseAll(player.level(), player, state);
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer tracker) {
            HammerStateHelper.syncToPlayer(target, tracker, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase == TickEvent.Phase.START) {
            if (HammerStateHelper.isPotModeActive(player)) {
                player.setSprinting(false);
            }
            return;
        }

        // END phase
        if (player.level().isClientSide) {
            return;
        }

        if (HammerStateHelper.isPotModeActive(player)) {
            player.setSprinting(false);
            HammerStateHelper.ensurePotEquipment(player);
            if (HammerStateHelper.canWalkOnLava(player) && player.isOnFire()) {
                player.clearFire();
            }
            if (player.getVehicle() instanceof Boat boat) {
                trackBoatFallBreak(player, boat);
                PLAYER_PEAK_AIR_Y.remove(player.getUUID());
            } else {
                trackPlayerBigFall(player);
            }
            checkPotAdvancements(player);
        } else {
            PLAYER_PEAK_AIR_Y.remove(player.getUUID());
        }

        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state != null) {
            float prevYaw = state.getPlaneYaw();
            float prevAngle = state.getArmAngle();
            float prevLen = state.getCurrentLength();
            boolean prevExt = state.isExtending();
            boolean prevRet = state.isRetracting();
            boolean prevGrounded = state.isGrounded();

            HammerSimulation.tick(player, state);

            if (player instanceof ServerPlayer serverPlayer) {
                boolean changed = Math.abs(state.getPlaneYaw() - prevYaw) > 0.01F
                        || Math.abs(state.getArmAngle() - prevAngle) > 0.01F
                        || Math.abs(state.getCurrentLength() - prevLen) > 0.001F
                        || state.isExtending() != prevExt
                        || state.isRetracting() != prevRet
                        || state.isGrounded() != prevGrounded;
                if (changed || serverPlayer.tickCount % 20 == 0) {
                    HammerStateHelper.syncToClient(serverPlayer, false);
                }
            }
        }
    }

    // --- Slot 0 Hammer & Feet Pot Boots Drop / Death Protection ---

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        if (HammerStateHelper.isPotModeActive(player)
                && HammerStateHelper.isLockedPotItem(event.getEntity().getItem())) {
            event.setCanceled(true);
            HammerStateHelper.ensurePotEquipment(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) {
            event.getDrops().removeIf(itemEntity -> HammerStateHelper.isLockedPotItem(itemEntity.getItem()));
        }
    }

    // --- Cancel Vanilla Left/Right Click Actions While Holding Hammer & Block Boots Swap ---

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (shouldCancelHammerVanillaAction(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (shouldCancelHammerVanillaAction(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (shouldCancelHammerVanillaAction(player)) {
            event.setCanceled(true);
            return;
        }
        // Prevent right-click auto-equip swapping another pair of boots over Pot Boots
        if (HammerStateHelper.isPotModeActive(player)) {
            Equipable equipable = Equipable.get(event.getItemStack());
            if (equipable != null && equipable.getEquipmentSlot() == EquipmentSlot.FEET) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (shouldCancelHammerVanillaAction(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (shouldCancelHammerVanillaAction(player)
                || (HammerStateHelper.isPotModeActive(player) && HammerCombat.isOwnVehicle(player, event.getTarget()))) {
            event.setCanceled(true);
        }
    }

    private static boolean shouldCancelHammerVanillaAction(Player player) {
        return HammerStateHelper.isPotModeActive(player) && HammerStateHelper.isHoldingHammer(player);
    }

    // --- Pot Blessing: Fall Damage & Knockback Immunity ---

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && HammerStateHelper.isPotModeActive(player)) {
            event.setDamageMultiplier(0.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player
                && HammerStateHelper.canWalkOnLava(player)
                && isLavaOrFireDamage(event.getSource())) {
            player.clearFire();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (event.getSource().is(DamageTypes.FALL) && HammerStateHelper.isPotModeActive(player)) {
                event.setCanceled(true);
            } else if (HammerStateHelper.canWalkOnLava(player) && isLavaOrFireDamage(event.getSource())) {
                player.clearFire();
                event.setCanceled(true);
            }
        }
    }

    private static boolean isLavaOrFireDamage(DamageSource source) {
        return source.is(DamageTypes.LAVA)
                || source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE);
    }

    private static void trackBoatFallBreak(Player player, Boat boat) {
        if (!boat.isAlive()) {
            BOAT_PEAK_AIR_Y.remove(boat.getId());
            return;
        }
        int boatId = boat.getId();
        boolean inOrOnWater = boat.isInWater()
                || boat.isUnderWater()
                || HammerCollision.isWaterNear(boat.level(), boat.position());

        if (inOrOnWater) {
            // Landing in water safely resets fall tracking
            BOAT_PEAK_AIR_Y.remove(boatId);
            return;
        }

        if (!boat.onGround()) {
            BOAT_PEAK_AIR_Y.merge(boatId, boat.getY(), Math::max);
            return;
        }

        Double peakY = BOAT_PEAK_AIR_Y.remove(boatId);
        if (peakY == null) {
            return;
        }

        double fallHeight = peakY - boat.getY();
        if (fallHeight >= HammeringupConfig.BOAT_BREAK_FALL_HEIGHT.get()) {
            Vec3 pos = boat.position();
            ItemStack dropStack = new ItemStack(boat.getDropItem());
            ServerLevel serverLevel = (ServerLevel) boat.level();

            // Copy passengers before ejecting so both driver and passenger get the advancement
            List<Entity> passengers = List.copyOf(boat.getPassengers());
            boat.ejectPassengers();
            boat.discard();

            ItemEntity dropEntity = new ItemEntity(serverLevel, pos.x, pos.y + 0.2, pos.z, dropStack);
            dropEntity.setDefaultPickUpDelay();
            serverLevel.addFreshEntity(dropEntity);

            serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
            HammerParticleHelper.spawnBoatBreak(serverLevel, pos);
            for (Entity passenger : passengers) {
                if (passenger instanceof Player rider && HammerStateHelper.isPotModeActive(rider)) {
                    HammerAdvancements.grant(rider, HammerAdvancements.BOAT_CRASH);
                }
            }
        }
    }

    private static void trackPlayerBigFall(Player player) {
        UUID id = player.getUUID();
        if (player.isInWater() || player.onClimbable()) {
            PLAYER_PEAK_AIR_Y.remove(id);
            return;
        }
        if (!player.onGround()) {
            PLAYER_PEAK_AIR_Y.merge(id, player.getY(), Math::max);
            return;
        }
        Double peakY = PLAYER_PEAK_AIR_Y.remove(id);
        if (peakY != null && (peakY - player.getY()) >= BIG_FALL_THRESHOLD) {
            HammerAdvancements.grant(player, HammerAdvancements.BIG_FALL);
        }
    }

    private static void checkPotAdvancements(Player player) {
        // Climbing ladders, vines, or scaffolding in pot mode
        if (player.onClimbable() && Math.abs(player.getY() - player.yo) > 0.02) {
            HammerAdvancements.grant(player, HammerAdvancements.CLIMB_BY_HAND);
        }

        // High altitude (Y >= 160)
        if (player.getY() >= HIGH_ALTITUDE_Y) {
            HammerAdvancements.grant(player, HammerAdvancements.HIGH_ALTITUDE);
        }

        // Standing on lava with Netherite+ tier
        if (HammerStateHelper.canWalkOnLava(player)
                && player.onGround()
                && HammerCollision.isLavaNear(player.level(), player.position().add(0.0, -0.1, 0.0))) {
            HammerAdvancements.grant(player, HammerAdvancements.LAVA_WALKER);
        }

        // Bottomless Pot: flying near the End void with Ultimate tier
        HammerTier tier = HammerStateHelper.getTier(player);
        if (tier.canVoidHook()
                && player.level().dimension() == Level.END
                && player.getY() <= END_VOID_Y_THRESHOLD
                && !player.onGround()) {
            HammerState state = HammerStateHelper.getStateOrNull(player);
            if (state != null && (state.isAnchorVoid() || player.getDeltaMovement().lengthSqr() > 0.02)) {
                HammerAdvancements.grant(player, HammerAdvancements.BOTTOMLESS_POT);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof Player player
                && !player.level().isClientSide
                && HammerStateHelper.isPotModeActive(player)
                && event.getSource().is(DamageTypes.DROWN)
                && event.getAmount() > 0.0F) {
            HammerAdvancements.grant(player, HammerAdvancements.POT_NEMESIS);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide || !HammerStateHelper.isPotModeActive(player)) {
            return;
        }
        Block block = event.getState().getBlock();
        if (block instanceof DecoratedPotBlock || block instanceof FlowerPotBlock) {
            HammerAdvancements.grant(player, HammerAdvancements.CANNIBALISM);
        }
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Player player && HammerStateHelper.isPotModeActive(player)) {
            event.setCanceled(true);
        }
    }
}
