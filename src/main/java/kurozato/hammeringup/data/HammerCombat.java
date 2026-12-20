package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class HammerCombat {
    private HammerCombat() {
    }

    /**
     * Checks for LivingEntity targets along the hammer tip sweep (prevTipPos -> currTipPos)
     * and applies stone-sword-equivalent damage, directional knockback, and hit sound on server.
     */
    public static void checkAndAttack(
            Player player,
            HammerState state,
            @Nullable Vec3 prevTipPos,
            Vec3 currTipPos
    ) {
        Level level = player.level();
        if (level.isClientSide) {
            return;
        }

        float absAngVel = Math.abs(state.getAngularVelocity());
        if (absAngVel < HammeringupConfig.ATTACK_MIN_ANGULAR_SPEED.get().floatValue()) {
            return;
        }

        Vec3 sweepStart = (prevTipPos != null && prevTipPos.distanceToSqr(currTipPos) < 25.0)
                ? prevTipPos
                : currTipPos;

        double radius = HammeringupConfig.ATTACK_HITBOX_RADIUS.get();
        AABB sweepBox = new AABB(
                Math.min(sweepStart.x, currTipPos.x) - radius,
                Math.min(sweepStart.y, currTipPos.y) - radius,
                Math.min(sweepStart.z, currTipPos.z) - radius,
                Math.max(sweepStart.x, currTipPos.x) + radius,
                Math.max(sweepStart.y, currTipPos.y) + radius,
                Math.max(sweepStart.z, currTipPos.z) + radius
        );

        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                sweepBox,
                target -> target != player
                        && !isOwnVehicle(player, target)
                        && target.isAlive()
                        && !target.isSpectator()
                        && !player.isAlliedTo(target)
                        && canHarmTarget(player, target)
        );

        if (candidates.isEmpty()) {
            return;
        }

        float damage = state.getTier().getAttackDamage();
        double knockback = HammeringupConfig.ATTACK_KNOCKBACK.get();
        Vec3 swingDelta = currTipPos.subtract(sweepStart);
        Vec3 swingDir = swingDelta.lengthSqr() > 1.0e-5
                ? swingDelta.normalize()
                : HammerMath.getHammerDirection(state.getPlaneYaw(), state.getArmAngle());

        for (LivingEntity target : candidates) {
            // Respect vanilla invulnerability frames to prevent abnormal multi-hits
            if (target.invulnerableTime > 10) {
                continue;
            }

            AABB inflatedTarget = target.getBoundingBox().inflate(radius);
            boolean hit = inflatedTarget.contains(currTipPos)
                    || inflatedTarget.contains(sweepStart)
                    || inflatedTarget.clip(sweepStart, currTipPos).isPresent();
            if (!hit) {
                continue;
            }

            boolean damaged = target.hurt(level.damageSources().playerAttack(player), damage);
            if (damaged) {
                if (knockback > 0.0) {
                    Vec3 horiz = new Vec3(swingDir.x, 0.0, swingDir.z);
                    if (horiz.lengthSqr() > 1.0e-5) {
                        horiz = horiz.normalize();
                    }
                    double lift = Math.max(0.18, Math.min(0.45, swingDir.y * 0.4 + 0.22));
                    target.push(horiz.x * knockback, lift, horiz.z * knockback);
                    target.hurtMarked = true;
                }
                HammerSoundHelper.playMobHit(player, target.position().add(0.0, target.getBbHeight() * 0.5, 0.0));
                if (target instanceof AbstractVillager) {
                    HammerAdvancements.grant(player, HammerAdvancements.SORRY_VILLAGER);
                }
            }
        }
    }

    /**
     * Checks server PvP setting and scoreboard team friendly-fire rules before applying
     * any damage, knockback, sound, particle, or hit-cooldown side effects.
     */
    private static boolean canHarmTarget(Player attacker, LivingEntity target) {
        if (target instanceof Player targetPlayer && attacker instanceof ServerPlayer serverAttacker) {
            return serverAttacker.canHarmPlayer(targetPlayer);
        }
        return true;
    }

    /**
     * Returns true if target is the player's direct vehicle, root vehicle (multi-seat/nested riding),
     * or any entity currently carrying the player. Works for both LivingEntity and non-LivingEntity vehicles.
     */
    public static boolean isOwnVehicle(Player player, Entity target) {
        if (target == null) {
            return false;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle != null && target == vehicle) {
            return true;
        }
        Entity rootVehicle = player.getRootVehicle();
        if (rootVehicle != player && target == rootVehicle) {
            return true;
        }
        return target.hasPassenger(player);
    }
}
