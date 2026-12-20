package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public final class HammerPhysics {
    private static final double COLLISION_PROBE_MARGIN = 0.05;
    private static final double SHIFT_PULL_UP_STEP_CAP = 0.08;

    private HammerPhysics() {
    }

    /**
     * Applies grounded hammer reaction forces (rotation push, ledge pull-up, rotation-scaled pogo,
     * retract pull-up, rotational momentum boost) and stabilization/water physics.
     */
    public static void applyPhysics(
            Player player,
            HammerState state,
            Vec3 pivot,
            float prevArmAngle,
            float candidateArmAngle,
            float lengthDelta,
            boolean inWater
    ) {
        if (player.isPassenger()) {
            return;
        }

        if (state.isAnchorClimbable() && state.getAnchorPos() != null) {
            applyClimbableLatchPhysics(player, state, state.getAnchorPos(), pivot);
            return;
        }

        Vec3 vel = player.getDeltaMovement();
        Vec3 impulse = Vec3.ZERO;

        if (state.isGrounded() && state.getAnchorPos() != null) {
            Vec3 anchor = state.getAnchorPos();
            Vec3 toPivot = pivot.subtract(anchor);
            double dist = toPivot.length();
            Vec3 radialDir = dist > 1.0e-4 ? toPivot.scale(1.0 / dist) : new Vec3(0.0, 1.0, 0.0);

            HammerTier tier = state.getTier();
            float baseAngSpeed = HammeringupConfig.BASE_ANGULAR_SPEED.get().floatValue() * tier.getRotationSpeedMultiplier();
            float effectiveAngSpeed = Math.max(
                    Math.abs(state.getAngularVelocity()),
                    state.getImpactBoostTicks() > 0 ? state.getImpactAngularSpeed() : 0.0F
            );
            float speedRatio = baseAngSpeed > 0.01F ? (effectiveAngSpeed / baseAngSpeed) : 0.0F;
            float rotBoostFactor = HammeringupConfig.ROTATION_BOOST_FACTOR.get().floatValue() + tier.getRotationBoostBonus();
            float rotBoost = 1.0F + speedRatio * rotBoostFactor;

            // 1. Rotation reaction (push against ground/wall, hook & scoop up ledges)
            if (Math.abs(state.getAngularVelocity()) > 0.01F) {
                double leverLen = Math.min(state.getCurrentLength(), dist + 0.5);
                Vec3 prevVirtualTip = pivot.add(
                        HammerMath.getHammerDirection(state.getPlaneYaw(), prevArmAngle).scale(leverLen)
                );
                Vec3 currVirtualTip = pivot.add(
                        HammerMath.getHammerDirection(state.getPlaneYaw(), candidateArmAngle).scale(leverLen)
                );
                Vec3 reaction = prevVirtualTip.subtract(currVirtualTip);

                double pushForce = HammeringupConfig.PUSH_FORCE.get() * rotBoost;
                double rx = reaction.x * pushForce;
                double ry = reaction.y * pushForce;
                double rz = reaction.z * pushForce;

                if (anchor.y > pivot.y - 0.15 && ry > 0.0) {
                    ry *= HammeringupConfig.PULL_UP_FORCE.get();
                }

                impulse = impulse.add(rx, ry, rz);
            }

            // 2. Pogo jump (rotation-energy dependent, upward-focused, no cooldown)
            if (lengthDelta > 0.001F) {
                float pogoAngSpeed = Math.max(effectiveAngSpeed, state.getRecentPeakAngularSpeed());
                float energyRatio = baseAngSpeed > 0.01F ? (pogoAngSpeed / baseAngSpeed) : 0.0F;
                float minFactor = HammeringupConfig.POGO_MIN_ROTATION_FACTOR.get().floatValue();
                float energyScale = Mth.clamp(minFactor + energyRatio * (1.0F - minFactor), minFactor, 2.0F);

                double pogoStrength = lengthDelta * HammeringupConfig.POGO_FORCE.get() * tier.getPogoForceMultiplier() * energyScale * rotBoost;
                double horizFactor = HammeringupConfig.POGO_HORIZONTAL_FACTOR.get();
                Vec3 pogoVec = new Vec3(
                        radialDir.x * pogoStrength * horizFactor,
                        radialDir.y * pogoStrength,
                        radialDir.z * pogoStrength * horizFactor
                );
                impulse = impulse.add(pogoVec);

                if (energyRatio >= 0.45F || state.isAnchorVoid()) {
                    boolean shouldSpawnFx = state.getPogoSoundCooldownTicks() == 0;
                    HammerSoundHelper.playStrongPogo(player, state, anchor, Math.max(energyRatio, 0.5F));
                    if (shouldSpawnFx) {
                        HammerParticleHelper.spawnStrongPogo(
                                player,
                                anchor,
                                state.getAnchorBlockPos(),
                                state.getAnchorSurfaceType(),
                                Math.max(energyRatio, 0.5F)
                        );
                    }
                }
            }

            // 3. Retract pull-in:
            //    - Shift hold: gentle pull toward anchor with strict anti-clipping and capped upward pull
            //    - Releasing Space: existing pull-up when hooked above shoulder
            boolean shiftRetractActive = state.isRetracting() && lengthDelta < -0.001F;
            if (shiftRetractActive) {
                double minPullDist = HammeringupConfig.SHIFT_RETRACT_MIN_PULL_DISTANCE.get();
                if (dist > minPullDist) {
                    double maxStep = dist - minPullDist;
                    double pullStrength = Math.min(
                            maxStep,
                            (-lengthDelta) * HammeringupConfig.SHIFT_RETRACT_PULL_FORCE.get()
                    );
                    Vec3 pullVec = radialDir.scale(-pullStrength);

                    // Keep Shift retract from acting as a strong vertical grapple
                    if (pullVec.y > 0.0) {
                        double maxUpSpeed = HammeringupConfig.SHIFT_RETRACT_MAX_UPWARD_SPEED.get();
                        double cappedY = Math.min(pullVec.y, SHIFT_PULL_UP_STEP_CAP);
                        double remainingUp = Math.max(0.0, maxUpSpeed - Math.max(0.0, vel.y));
                        cappedY = Math.min(cappedY, remainingUp);
                        pullVec = new Vec3(pullVec.x, cappedY, pullVec.z);
                    }

                    pullVec = filterPullForCollision(player, pullVec);
                    // Zero out any existing velocity pushing deeper into a contacted wall/ceiling/floor
                    vel = clampVelocityIntoContacts(player, vel, pullVec);
                    impulse = impulse.add(pullVec);
                } else {
                    vel = clampVelocityIntoContacts(player, vel, Vec3.ZERO);
                }
            } else if (lengthDelta < -0.001F && anchor.y > pivot.y - 0.15) {
                double pullStrength = (-lengthDelta) * HammeringupConfig.RETRACT_PULL_FORCE.get();
                impulse = impulse.add(radialDir.scale(-pullStrength));
            }

            // Apply water thrust boost and upward buoyancy assist when pushing in water
            if (inWater) {
                impulse = impulse.scale(HammeringupConfig.WATER_THRUST_MULTIPLIER.get());
                if (impulse.y > 0.01) {
                    impulse = impulse.add(0.0, HammeringupConfig.WATER_BUOYANCY_ASSIST.get(), 0.0);
                }
            }

            vel = vel.add(impulse);

            double damping = HammeringupConfig.GROUNDED_DAMPING.get();
            vel = vel.scale(damping);

            if (impulse.y > 0.04) {
                player.setOnGround(false);
            }
        } else if (!player.onGround() && !player.onClimbable()) {
            double airDrag = HammeringupConfig.AIR_DRAG.get();
            vel = new Vec3(vel.x * airDrag, vel.y, vel.z * airDrag);
        }

        // 4. Water sinking & buoyancy sink-speed cap (when submerged and not climbing)
        if (inWater && !player.onClimbable()) {
            double sinkAccel = HammeringupConfig.WATER_SINK_ACCELERATION.get();
            double maxSink = HammeringupConfig.WATER_MAX_SINK_SPEED.get();
            double nextY = vel.y;
            if (!state.isGrounded() || impulse.y <= 0.01) {
                nextY -= sinkAccel;
            }
            if (nextY < -maxSink) {
                nextY = -maxSink;
            }
            vel = new Vec3(vel.x, nextY, vel.z);
        }

        // 5. Clamp total speed to prevent clipping / infinite acceleration
        double maxSpeed = HammeringupConfig.MAX_PLAYER_SPEED.get();
        double speedSqr = vel.lengthSqr();
        if (speedSqr > maxSpeed * maxSpeed) {
            vel = vel.scale(maxSpeed / Math.sqrt(speedSqr));
        }

        player.setDeltaMovement(vel);
        player.fallDistance = 0.0F;
    }

    /**
     * Smoothly pulls the player toward a latched ladder/vine and arrests falling.
     * While holding Shift, gently tightens distance to stabilize posture without clipping into walls.
     */
    private static void applyClimbableLatchPhysics(Player player, HammerState state, Vec3 anchor, Vec3 pivot) {
        double pullSpeed = HammeringupConfig.CLIMBABLE_LATCH_PULL_SPEED.get();
        double baseHoldDist = HammeringupConfig.CLIMBABLE_LATCH_HOLD_DISTANCE.get();
        double holdDist = state.isRetracting() ? Math.max(0.60, baseHoldDist - 0.15) : baseHoldDist;

        Vec3 toAnchor = anchor.subtract(pivot);
        double dist = toAnchor.length();
        Vec3 vel;
        if (dist > holdDist && dist > 1.0e-4) {
            double step = Math.min(pullSpeed, (dist - holdDist) * 0.65);
            Vec3 candidatePull = toAnchor.scale(step / dist);
            if (candidatePull.y > 0.0) {
                double maxUp = HammeringupConfig.SHIFT_RETRACT_MAX_UPWARD_SPEED.get();
                candidatePull = new Vec3(candidatePull.x, Math.min(candidatePull.y, maxUp), candidatePull.z);
            }
            vel = filterPullForCollision(player, candidatePull);
        } else {
            // Hold position smoothly without falling
            vel = player.getDeltaMovement().scale(0.35);
            if (vel.y < 0.0) {
                vel = new Vec3(vel.x, 0.0, vel.z);
            }
            vel = filterPullForCollision(player, vel);
        }

        player.setDeltaMovement(vel);
        player.fallDistance = 0.0F;
    }

    /**
     * Filters a candidate pull vector against block/entity collisions around the player's bounding box
     * so pulling can never drive the player into a wall, ceiling, or floor.
     */
    private static Vec3 filterPullForCollision(Player player, Vec3 candidate) {
        if (candidate.lengthSqr() < 1.0e-9) {
            return Vec3.ZERO;
        }
        Level level = player.level();
        AABB box = player.getBoundingBox();

        double px = candidate.x;
        double py = candidate.y;
        double pz = candidate.z;

        // Immediately stop axis pull if the player is already flush against a block in that direction
        if (Math.abs(px) > 1.0e-5) {
            double probeX = Math.signum(px) * COLLISION_PROBE_MARGIN;
            if (!level.noCollision(player, box.move(probeX, 0.0, 0.0))) {
                px = 0.0;
            }
        }
        if (Math.abs(py) > 1.0e-5) {
            double probeY = Math.signum(py) * COLLISION_PROBE_MARGIN;
            if (!level.noCollision(player, box.move(0.0, probeY, 0.0))) {
                py = 0.0;
            }
        }
        if (Math.abs(pz) > 1.0e-5) {
            double probeZ = Math.signum(pz) * COLLISION_PROBE_MARGIN;
            if (!level.noCollision(player, box.move(0.0, 0.0, probeZ))) {
                pz = 0.0;
            }
        }

        Vec3 probed = new Vec3(px, py, pz);
        if (probed.lengthSqr() < 1.0e-9) {
            return Vec3.ZERO;
        }

        List<VoxelShape> entityCollisions = level.getEntityCollisions(player, box.expandTowards(probed));
        Vec3 allowed = Entity.collideBoundingBox(player, probed, box, level, entityCollisions);

        // If any axis is clipped by a collider, stop pulling along that axis completely
        double fx = (Math.abs(probed.x) > 1.0e-5 && Math.abs(allowed.x) < Math.abs(probed.x) * 0.99) ? 0.0 : probed.x;
        double fy = (Math.abs(probed.y) > 1.0e-5 && Math.abs(allowed.y) < Math.abs(probed.y) * 0.99) ? 0.0 : probed.y;
        double fz = (Math.abs(probed.z) > 1.0e-5 && Math.abs(allowed.z) < Math.abs(probed.z) * 0.99) ? 0.0 : probed.z;

        // Respect horizontal/vertical collision flags reported by the previous movement tick
        if (player.horizontalCollision) {
            if (Math.abs(fx) > 1.0e-5 && !level.noCollision(player, box.move(fx, 0.0, 0.0))) {
                fx = 0.0;
            }
            if (Math.abs(fz) > 1.0e-5 && !level.noCollision(player, box.move(0.0, 0.0, fz))) {
                fz = 0.0;
            }
        }
        if (player.verticalCollision && Math.abs(fy) > 1.0e-5 && !level.noCollision(player, box.move(0.0, fy, 0.0))) {
            fy = 0.0;
        }

        Vec3 filtered = new Vec3(fx, fy, fz);
        if (filtered.lengthSqr() > 1.0e-9 && !level.noCollision(player, box.move(filtered))) {
            return Vec3.ZERO;
        }
        return filtered;
    }

    /**
     * Cancels existing velocity components that would continue pressing the player into contacted blocks
     * during Shift retraction.
     */
    private static Vec3 clampVelocityIntoContacts(Player player, Vec3 vel, Vec3 filteredPull) {
        Level level = player.level();
        AABB box = player.getBoundingBox();
        double vx = vel.x;
        double vy = vel.y;
        double vz = vel.z;

        if (Math.abs(vx) > 1.0e-5 && filteredPull.x == 0.0
                && !level.noCollision(player, box.move(Math.signum(vx) * COLLISION_PROBE_MARGIN, 0.0, 0.0))) {
            vx = 0.0;
        }
        if (Math.abs(vy) > 1.0e-5 && filteredPull.y == 0.0
                && !level.noCollision(player, box.move(0.0, Math.signum(vy) * COLLISION_PROBE_MARGIN, 0.0))) {
            vy = 0.0;
        }
        if (Math.abs(vz) > 1.0e-5 && filteredPull.z == 0.0
                && !level.noCollision(player, box.move(0.0, 0.0, Math.signum(vz) * COLLISION_PROBE_MARGIN))) {
            vz = 0.0;
        }
        return new Vec3(vx, vy, vz);
    }

    /**
     * Applies a light push-off impulse when pressing Space to detach from a ladder/vine.
     */
    public static void applyClimbableDetachPush(Player player, Vec3 pivot, Vec3 anchor) {
        if (player.isPassenger()) {
            return;
        }
        double push = HammeringupConfig.CLIMBABLE_LATCH_DETACH_PUSH.get();
        Vec3 away = pivot.subtract(anchor);
        Vec3 horiz = new Vec3(away.x, 0.0, away.z);
        if (horiz.lengthSqr() > 1.0e-4) {
            horiz = horiz.normalize().scale(push);
        } else {
            horiz = Vec3.ZERO;
        }
        player.setDeltaMovement(horiz.x, Math.max(0.12, push * 0.45), horiz.z);
        player.setOnGround(false);
        player.fallDistance = 0.0F;
    }
}
