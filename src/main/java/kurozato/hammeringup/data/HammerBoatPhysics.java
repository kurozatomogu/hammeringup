package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;

public final class HammerBoatPhysics {
    private HammerBoatPhysics() {
    }

    /**
     * Applies 3D hammer physics (rotation push/pull, rotation-scaled pogo jump,
     * retract pull-up, and water steering torque) to the ridden Boat entity.
     *
     * Velocity and yaw mutations execute strictly on the controlling local instance
     * (boat.isControlledByLocalInstance()) to match vanilla client-authoritative Boat
     * movement and avoid server/client rubberbanding. Sound & particle feedback runs on server.
     */
    public static void applyBoatPhysics(
            Player player,
            Boat boat,
            HammerState state,
            Vec3 pivot,
            float prevArmAngle,
            float candidateArmAngle,
            float lengthDelta
    ) {
        if (boat.getControllingPassenger() != player) {
            return;
        }

        boolean isLocalController = boat.isControlledByLocalInstance();
        boolean isSubmerged = (boat instanceof IBoatPaddleControl ctrl && ctrl.hammeringup$isSubmerged())
                || boat.isUnderWater();

        // If the boat somehow dipped underwater, allow smooth buoyancy recovery without sinking
        if (isLocalController && isSubmerged) {
            Vec3 vel = boat.getDeltaMovement();
            if (vel.y < 0.08) {
                boat.setDeltaMovement(vel.x, Math.min(0.12, vel.y + 0.05), vel.z);
            }
        }

        if (!state.isGrounded() || state.getAnchorPos() == null) {
            return;
        }

        Vec3 anchor = state.getAnchorPos();
        boolean isWaterAnchor = state.isAnchorWater();
        boolean boatInWater = isWaterAnchor || boat.isInWater() || isSubmerged;

        Vec3 toPivot = pivot.subtract(anchor);
        double dist = toPivot.length();
        Vec3 radialDir = dist > 1.0e-4 ? toPivot.scale(1.0 / dist) : new Vec3(0.0, 1.0, 0.0);

        HammerTier tier = state.getTier();
        float baseAngSpeed = HammeringupConfig.BASE_ANGULAR_SPEED.get().floatValue() * tier.getRotationSpeedMultiplier();
        float absAngVel = Math.abs(state.getAngularVelocity());
        float effectiveAngSpeed = Math.max(
                absAngVel,
                state.getImpactBoostTicks() > 0 ? state.getImpactAngularSpeed() : 0.0F
        );
        float speedRatio = baseAngSpeed > 0.01F ? (effectiveAngSpeed / baseAngSpeed) : 0.0F;
        float rotBoostFactor = HammeringupConfig.ROTATION_BOOST_FACTOR.get().floatValue() + tier.getRotationBoostBonus();
        float rotBoost = 1.0F + speedRatio * rotBoostFactor;

        double boatPushMult = HammeringupConfig.BOAT_PUSH_FORCE_MULTIPLIER.get();
        double boatHorizMult = HammeringupConfig.BOAT_HORIZONTAL_FORCE_MULTIPLIER.get();
        double boatPogoMult = HammeringupConfig.BOAT_POGO_FORCE_MULTIPLIER.get() * tier.getPogoForceMultiplier();

        Vec3 impulse = Vec3.ZERO;
        float yawTorqueDelta = 0.0F;

        // 1. Rotation reaction (strong horizontal rowing + vertical lift off ground, walls, or water surface)
        if (absAngVel > 0.01F) {
            double leverLen = Math.min(state.getCurrentLength(), dist + 0.5);
            Vec3 prevVirtualTip = pivot.add(
                    HammerMath.getHammerDirection(state.getPlaneYaw(), prevArmAngle).scale(leverLen)
            );
            Vec3 currVirtualTip = pivot.add(
                    HammerMath.getHammerDirection(state.getPlaneYaw(), candidateArmAngle).scale(leverLen)
            );
            Vec3 reaction = prevVirtualTip.subtract(currVirtualTip);

            double pushForce = HammeringupConfig.PUSH_FORCE.get() * boatPushMult * rotBoost;
            double rx = reaction.x * pushForce * boatHorizMult;
            double ry = reaction.y * pushForce;
            double rz = reaction.z * pushForce * boatHorizMult;

            if (!isWaterAnchor && anchor.y > pivot.y - 0.15 && ry > 0.0) {
                ry *= HammeringupConfig.PULL_UP_FORCE.get();
            }

            // Never push a boat downward into water
            if (boatInWater && ry < 0.0) {
                ry = 0.0;
            }

            impulse = impulse.add(rx, ry, rz);

            // Water surface paddle thrust bonus, steering torque, & splash feedback
            if (isWaterAnchor) {
                double paddleThrust = HammeringupConfig.BOAT_PADDLE_THRUST.get();
                Vec3 horizThrust = new Vec3(reaction.x * paddleThrust, 0.0, reaction.z * paddleThrust);
                impulse = impulse.add(horizThrust.x, 0.0, horizThrust.z);

                Vec3 r = anchor.subtract(boat.position());
                double torque = r.x * horizThrust.z - r.z * horizThrust.x;
                float turnRate = HammeringupConfig.BOAT_PADDLE_TURN_RATE.get().floatValue();
                // Feed into Boat's deltaRotation (scaled down slightly since deltaRotation persists with invFriction)
                yawTorqueDelta = Mth.clamp((float) (torque * turnRate * 0.30), -3.5F, 3.5F);

                if (!player.level().isClientSide) {
                    HammerAdvancements.grant(player, HammerAdvancements.BOAT_PADDLE);
                    boolean shouldSplash = state.getPaddleSoundCooldownTicks() == 0;
                    HammerSoundHelper.playBoatPaddle(player, state, anchor, speedRatio);
                    if (shouldSplash) {
                        HammerParticleHelper.spawnWaterSplash(player, anchor, speedRatio);
                    }
                }
            }
        }

        // 2. Pogo jump (rotation-energy dependent, with strong boat horizontal carry)
        if (lengthDelta > 0.001F) {
            float pogoAngSpeed = Math.max(effectiveAngSpeed, state.getRecentPeakAngularSpeed());
            float energyRatio = baseAngSpeed > 0.01F ? (pogoAngSpeed / baseAngSpeed) : 0.0F;
            float minFactor = HammeringupConfig.POGO_MIN_ROTATION_FACTOR.get().floatValue();
            float energyScale = Mth.clamp(minFactor + energyRatio * (1.0F - minFactor), minFactor, 2.0F);

            double pogoStrength = lengthDelta * HammeringupConfig.POGO_FORCE.get() * boatPogoMult * energyScale * rotBoost;
            double boatPogoHorizFactor = Mth.clamp(boatHorizMult * 0.65, 0.5, 1.8);
            double pogoY = radialDir.y * pogoStrength;
            if (boatInWater && pogoY < 0.0) {
                pogoY = 0.0;
            }

            Vec3 pogoVec = new Vec3(
                    radialDir.x * pogoStrength * boatPogoHorizFactor,
                    pogoY,
                    radialDir.z * pogoStrength * boatPogoHorizFactor
            );
            impulse = impulse.add(pogoVec);

            if (!player.level().isClientSide && energyRatio >= 0.45F) {
                boolean shouldSpawnPogoFx = state.getPogoSoundCooldownTicks() == 0;
                HammerSoundHelper.playStrongPogo(player, state, anchor, energyRatio);
                if (shouldSpawnPogoFx) {
                    HammerParticleHelper.spawnStrongPogo(player, anchor, state.getAnchorBlockPos(), state.getAnchorSurfaceType(), energyRatio);
                }
            }
        }

        // 3. Retract pull-up when hooked on a solid upper ledge/shoreline
        if (lengthDelta < -0.001F && !isWaterAnchor && anchor.y > pivot.y - 0.15) {
            double pullStrength = (-lengthDelta) * HammeringupConfig.RETRACT_PULL_FORCE.get() * boatPushMult;
            Vec3 pullVec = radialDir.scale(-pullStrength);
            double pullY = boatInWater ? Math.max(0.0, pullVec.y) : pullVec.y;
            impulse = impulse.add(pullVec.x, pullY, pullVec.z);
        }

        // Final safety clamp: never inject downward velocity into a boat on/in water
        if (boatInWater && impulse.y < 0.0) {
            impulse = new Vec3(impulse.x, 0.0, impulse.z);
        }

        // Only the controlling client mutates Boat velocity & deltaRotation (vanilla client-authoritative model)
        if (!isLocalController) {
            return;
        }

        if (Math.abs(yawTorqueDelta) > 0.01F && boat instanceof IBoatPaddleControl paddleControl) {
            paddleControl.hammeringup$addPaddleYaw(yawTorqueDelta);
        }

        if (impulse.lengthSqr() < 1.0e-7) {
            return;
        }

        Vec3 currentVel = boat.getDeltaMovement();
        double damping = HammeringupConfig.BOAT_PADDLE_DAMPING.get();
        double vx = (currentVel.x + impulse.x) * damping;
        double vz = (currentVel.z + impulse.z) * damping;

        // Additive Y update that preserves vanilla floatBoat() buoyancy
        double vy = currentVel.y + impulse.y;
        double maxVert = HammeringupConfig.BOAT_MAX_VERTICAL_SPEED.get();
        if (vy > maxVert) {
            vy = maxVert;
        } else if (boatInWater && vy < currentVel.y) {
            vy = currentVel.y;
        }

        double maxHoriz = HammeringupConfig.BOAT_MAX_SPEED.get();
        double horizSqr = vx * vx + vz * vz;
        if (horizSqr > maxHoriz * maxHoriz) {
            double scale = maxHoriz / Math.sqrt(horizSqr);
            vx *= scale;
            vz *= scale;
        }

        if (impulse.y > 0.04) {
            boat.setOnGround(false);
        }

        boat.setDeltaMovement(vx, vy, vz);
        boat.fallDistance = 0.0F;
    }
}
