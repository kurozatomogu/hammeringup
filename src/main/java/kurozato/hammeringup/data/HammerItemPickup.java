package kurozato.hammeringup.data;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Allows hooking dropped ItemEntities with the hammer tip, smoothly carrying them
 * along the tip, and retrieving them into the player's inventory.
 */
public final class HammerItemPickup {
    private static final double COLLECT_DISTANCE = 1.8;
    private static final int RETRACT_COLLECT_MIN_TICKS = 4;
    private static final int AUTO_COLLECT_TICKS = 35;

    private HammerItemPickup() {
    }

    public static void tick(
            Player player,
            HammerState state,
            @Nullable Vec3 prevTipPos,
            Vec3 currTipPos,
            boolean holdingHammer,
            float lengthDelta
    ) {
        Level level = player.level();
        if (level.isClientSide) {
            return;
        }

        if (!HammeringupConfig.ITEM_HOOK_ENABLED.get()
                || !holdingHammer
                || !HammerStateHelper.isPotModeActive(player, state)) {
            releaseAll(level, player, state);
            return;
        }

        double radius = HammeringupConfig.ITEM_HOOK_RADIUS.get() + state.getTier().getItemHookRadiusBonus();
        Map<Integer, Integer> hooked = state.getHookedItems();

        // 1. Detect newly touched dropped items along the tip sweep
        Vec3 sweepStart = (prevTipPos != null && prevTipPos.distanceToSqr(currTipPos) < 25.0)
                ? prevTipPos
                : currTipPos;

        AABB sweepBox = new AABB(
                Math.min(sweepStart.x, currTipPos.x) - radius,
                Math.min(sweepStart.y, currTipPos.y) - radius,
                Math.min(sweepStart.z, currTipPos.z) - radius,
                Math.max(sweepStart.x, currTipPos.x) + radius,
                Math.max(sweepStart.y, currTipPos.y) + radius,
                Math.max(sweepStart.z, currTipPos.z) + radius
        );

        List<ItemEntity> candidates = level.getEntitiesOfClass(
                ItemEntity.class,
                sweepBox,
                item -> item.isAlive()
                        && !item.isRemoved()
                        && !item.getItem().isEmpty()
                        && !item.hasPickUpDelay()
        );

        boolean playedHookSoundThisTick = false;
        for (ItemEntity item : candidates) {
            if (hooked.containsKey(item.getId()) || isHookedByOtherPlayer(level, player, item.getId())) {
                continue;
            }
            AABB inflated = item.getBoundingBox().inflate(radius);
            boolean hit = inflated.contains(currTipPos)
                    || inflated.contains(sweepStart)
                    || inflated.clip(sweepStart, currTipPos).isPresent();
            if (!hit) {
                continue;
            }
            hooked.put(item.getId(), 0);
            item.setNoGravity(true);
            if (!playedHookSoundThisTick) {
                HammerSoundHelper.playItemHook(player, item.position());
                playedHookSoundThisTick = true;
            }
        }

        if (hooked.isEmpty()) {
            return;
        }

        // 2. Update hooked items: follow tip, collect near player / on retract / after duration, or safely detach
        Vec3 playerCenter = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
        double maxFollowDistance = Math.max(2.6, radius * 3.5);
        boolean isRetracting = lengthDelta < -0.001F;

        Iterator<Map.Entry<Integer, Integer>> it = hooked.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> entry = it.next();
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof ItemEntity item) || !item.isAlive() || item.isRemoved() || item.getItem().isEmpty()) {
                it.remove();
                continue;
            }

            int ticks = entry.getValue() + 1;
            entry.setValue(ticks);

            // Detach safely if snagged behind terrain far from the tip
            if (item.position().distanceTo(currTipPos) > maxFollowDistance) {
                item.setNoGravity(false);
                it.remove();
                continue;
            }

            double distToPlayer = item.position().distanceTo(playerCenter);
            boolean shouldCollect = distToPlayer <= COLLECT_DISTANCE
                    || (isRetracting && ticks >= RETRACT_COLLECT_MIN_TICKS)
                    || ticks >= AUTO_COLLECT_TICKS;

            if (shouldCollect) {
                item.setNoGravity(false);
                item.setDeltaMovement(Vec3.ZERO);
                item.setPos(playerCenter.x, playerCenter.y, playerCenter.z);
                item.setNoPickUpDelay();
                item.playerTouch(player);
                HammerAdvancements.grant(player, HammerAdvancements.HOOK_ITEM);
                it.remove();
            } else {
                // Smoothly pull item toward hammer tip while keeping block collision intact
                item.setNoGravity(true);
                Vec3 toTip = currTipPos.subtract(item.position());
                Vec3 followVel = toTip.scale(0.55);
                double maxPullSpeed = 1.25;
                if (followVel.lengthSqr() > maxPullSpeed * maxPullSpeed) {
                    followVel = followVel.normalize().scale(maxPullSpeed);
                }
                item.setDeltaMovement(followVel);
                item.hurtMarked = true;
            }
        }
    }

    public static void releaseAll(Level level, HammerState state) {
        releaseAll(level, null, state);
    }

    public static void releaseAll(Level level, @Nullable Player owner, HammerState state) {
        if (!state.hasHookedItems()) {
            return;
        }
        for (int id : state.getHookedItems().keySet()) {
            if (isHookedByOtherPlayer(level, owner, id)) {
                continue;
            }
            Entity entity = level.getEntity(id);
            if (entity instanceof ItemEntity item && item.isAlive()) {
                item.setNoGravity(false);
            }
        }
        state.getHookedItems().clear();
    }

    private static boolean isHookedByOtherPlayer(Level level, @Nullable Player self, int itemId) {
        for (Player other : level.players()) {
            if (other == self) {
                continue;
            }
            HammerState otherState = HammerStateHelper.getStateOrNull(other);
            if (otherState != null && otherState.getHookedItems().containsKey(itemId)) {
                return true;
            }
        }
        return false;
    }
}
