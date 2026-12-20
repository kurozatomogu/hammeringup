package kurozato.hammeringup.data;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class HammerSimulation {
    private HammerSimulation() {
    }

    public static void tick(Player player, HammerState state) {
        state.snapshotPrevious();
        state.tickSoundCooldowns();
        state.tickClimbableCooldown();

        HammerTier tier = state.getTier();
        float baseLen = HammeringupConfig.BASE_LENGTH.get().floatValue();
        float maxLen = Math.max(baseLen, HammeringupConfig.MAX_LENGTH.get().floatValue() + tier.getMaxLengthBonus());

        if (!state.isInitialized()) {
            state.setPlaneYaw(Mth.wrapDegrees(player.getYRot()));
            state.setCurrentLength(baseLen);
            state.setEffectiveLength(baseLen);
            state.setInitialized(true);
            state.snapInterpolationToCurrent();
        }

        if (!HammerStateHelper.isPotModeActive(player, state)) {
            HammerItemPickup.releaseAll(player.level(), player, state);
            state.clearInputs();
            state.setExtending(false);
            state.setRetracting(false);
            state.setAngularVelocity(0.0F);
            state.setRetractBoostTicks(0);
            state.resetMomentumState();
            state.clearAnchor();
            state.setEffectiveLength(state.getCurrentLength());
            state.setPrevTipPos(null);
            return;
        }

        boolean holdingHammer = HammerStateHelper.isHoldingHammer(player);
        boolean ridingBoat = player.getVehicle() instanceof Boat;
        boolean inWater = player.isInWater() && !player.isPassenger();

        boolean rotFwd = holdingHammer && state.isRotateForwardInput();
        boolean rotBack = holdingHammer && state.isRotateBackwardInput();
        boolean extendHeld = holdingHammer && state.isExtendInput();
        // Vehicle priority: never allow retract while riding any vehicle
        boolean retractHeld = holdingHammer && !player.isPassenger() && state.isRetractInput();

        // 1. Handle length extension (Space), retraction (Shift), simultaneous hold, and return to default length
        float minLen = Math.min(baseLen, HammeringupConfig.MIN_LENGTH.get().floatValue());
        boolean bothHeld = extendHeld && retractHeld;
        boolean activelyExtending = extendHeld && !retractHeld;
        boolean activelyRetracting = retractHeld && !extendHeld;

        state.setExtending(activelyExtending);
        state.setRetracting(activelyRetracting);

        float prevLen = state.getCurrentLength();
        float currLen = prevLen;
        boolean isReturningFromExtend = false;

        if (bothHeld) {
            // Space + Shift held together: keep current length unchanged
        } else if (activelyExtending) {
            if (currLen < maxLen) {
                float extendSpeed = HammeringupConfig.EXTEND_SPEED.get().floatValue();
                currLen = Math.min(maxLen, currLen + extendSpeed);
            }
        } else if (activelyRetracting) {
            if (currLen > minLen) {
                // Constant retract speed shared across all tiers
                float shiftRetractSpeed = HammeringupConfig.SHIFT_RETRACT_SPEED.get().floatValue();
                currLen = Math.max(minLen, currLen - shiftRetractSpeed);
            }
        } else {
            if (currLen > baseLen) {
                isReturningFromExtend = currLen > baseLen + 0.001F;
                float retractSpeed = HammeringupConfig.RETRACT_SPEED.get().floatValue();
                currLen = Math.max(baseLen, currLen - retractSpeed);
            } else if (currLen < baseLen) {
                float returnSpeed = HammeringupConfig.SHIFT_RETRACT_SPEED.get().floatValue();
                currLen = Math.min(baseLen, currLen + returnSpeed);
            }
        }
        float lengthDelta = currLen - prevLen;
        state.setCurrentLength(currLen);

        if (isReturningFromExtend) {
            state.setRetractBoostTicks(HammeringupConfig.RETRACT_BOOST_DURATION_TICKS.get());
        } else if (state.getRetractBoostTicks() > 0) {
            state.setRetractBoostTicks(state.getRetractBoostTicks() - 1);
        }

        if (state.getImpactBoostTicks() > 0) {
            state.setImpactBoostTicks(state.getImpactBoostTicks() - 1);
        }

        // 2. Rotation direction & tier/environment speed modifiers
        int dir = 0;
        if (rotFwd && !rotBack) {
            dir = -1;
        } else if (rotBack && !rotFwd) {
            dir = 1;
        }

        float baseAngularSpeed = HammeringupConfig.BASE_ANGULAR_SPEED.get().floatValue()
                * tier.getRotationSpeedMultiplier();
        float multiplier = 1.0F;

        // Moment of inertia slowdown as handle extends toward maxLength
        float extendFraction = (maxLen > baseLen + 0.001F)
                ? Mth.clamp((currLen - baseLen) / (maxLen - baseLen), 0.0F, 1.0F)
                : 0.0F;
        float extendedRotMult = Mth.lerp(
                extendFraction,
                1.0F,
                HammeringupConfig.EXTENDED_ROTATION_MULTIPLIER.get().floatValue()
        );
        multiplier *= extendedRotMult;

        // Airborne retract boost (only when returning from Space extend)
        if (!state.isGrounded() && (isReturningFromExtend || state.getRetractBoostTicks() > 0)) {
            multiplier *= HammeringupConfig.AIR_RETRACT_ROTATION_MULTIPLIER.get().floatValue();
        }

        // Water rotation resistance (reduced by Diamond+ tier, excluded while riding a boat)
        if (inWater) {
            float waterMult = Mth.clamp(
                    HammeringupConfig.WATER_ROTATION_MULTIPLIER.get().floatValue() + tier.getWaterRotationBonus(),
                    0.1F,
                    1.0F
            );
            multiplier *= waterMult;
        }

        float angularVel = dir * baseAngularSpeed * multiplier;
        state.setAngularVelocity(angularVel);
        state.updateRecentPeakAngularSpeed(
                Math.abs(angularVel),
                HammeringupConfig.POGO_MOMENTUM_WINDOW_TICKS.get()
        );

        float prevArmAngle = state.getArmAngle();
        float candidateArmAngle = Mth.positiveModulo(prevArmAngle + angularVel, 360.0F);

        // 3. View-following planeYaw ONLY when not grounded
        if (!state.isGrounded()) {
            float followMult = HammeringupConfig.YAW_FOLLOW_SPEED_MULTIPLIER.get().floatValue();
            float maxYawStep = HammerMath.computeYawFollowSpeedDegPerTick(baseAngularSpeed, followMult);
            float diff = Mth.wrapDegrees(player.getYRot() - state.getPlaneYaw());
            float step = Mth.clamp(diff, -maxYawStep, maxYawStep);
            state.setPlaneYaw(Mth.wrapDegrees(state.getPlaneYaw() + step));
        }

        Vec3 pivot = HammerMath.getShoulderPivot(player, 1.0F);
        Vec3 prevTipPos = state.getPrevTipPos();
        Vec3 desiredTip = HammerMath.getHammerTip(player, state.getPlaneYaw(), candidateArmAngle, currLen, 1.0F);
        Vec3 finalTipPos = desiredTip;

        boolean includeWater = ridingBoat;
        boolean includeLava = !ridingBoat && tier.canWalkOnLava();
        double extraGrip = tier.getTipGripBonus();

        // 4. Unified climbable / terrain / water / lava / Ultimate Void Hook anchor lifecycle
        if (!holdingHammer) {
            state.clearAnchor();
            state.setArmAngle(candidateArmAngle);
            state.setEffectiveLength(currLen);
        } else if (!state.isGrounded()) {
            HammerCollision.HitInfo climbHit = (!ridingBoat && state.getClimbableCooldownTicks() == 0)
                    ? HammerCollision.detectClimbableContact(player.level(), pivot, desiredTip, prevTipPos)
                    : null;
            if (climbHit != null) {
                state.setGrounded(true);
                state.setAnchorPos(climbHit.position());
                state.setAnchorNormal(climbHit.normal());
                state.setAnchorBlockPos(climbHit.blockPos());
                state.setAnchorSurfaceType(HammerState.SurfaceType.CLIMBABLE);
                state.setArmAngle(HammerMath.projectArmAngle(state.getPlaneYaw(), pivot, climbHit.position()));
                state.setEffectiveLength((float) Math.min(currLen, pivot.distanceTo(climbHit.position())));
                finalTipPos = climbHit.position();

                boolean isLadder = player.level().getBlockState(climbHit.blockPos()).getBlock() instanceof LadderBlock;
                HammerSoundHelper.playClimbableLatch(player, climbHit.position(), isLadder);
            } else {
                HammerCollision.HitInfo hit = HammerCollision.detectContact(
                        player, pivot, desiredTip, prevTipPos, includeWater, includeLava, extraGrip
                );
                if (hit != null) {
                    state.setGrounded(true);
                    state.setAnchorPos(hit.position());
                    state.setAnchorNormal(hit.normal());
                    state.setAnchorBlockPos(hit.blockPos());
                    state.setAnchorSurfaceType(hit.surfaceType());

                    float absAngVel = Math.abs(angularVel);
                    if (absAngVel > 0.01F) {
                        state.setImpactAngularSpeed(absAngVel);
                        state.setImpactBoostTicks(HammeringupConfig.IMPACT_BOOST_WINDOW_TICKS.get());
                    }
                    state.setArmAngle(HammerMath.projectArmAngle(state.getPlaneYaw(), pivot, hit.position()));
                    state.setEffectiveLength((float) Math.min(currLen, pivot.distanceTo(hit.position())));
                    finalTipPos = hit.position();

                    float speedRatio = baseAngularSpeed > 0.01F ? (absAngVel / baseAngularSpeed) : 0.0F;
                    if (hit.surfaceType() == HammerState.SurfaceType.SOLID) {
                        HammerSoundHelper.playTerrainImpact(player, hit.position(), absAngVel);
                    } else if (hit.surfaceType() == HammerState.SurfaceType.LAVA) {
                        HammerSoundHelper.playLavaImpact(player, hit.position(), speedRatio);
                        HammerAdvancements.grant(player, HammerAdvancements.LAVA_WALKER);
                    }
                    HammerParticleHelper.spawnTerrainImpact(player, hit.position(), hit.blockPos(), hit.surfaceType(), speedRatio);
                } else if (tier.canVoidHook() && activelyExtending) {
                    // Tier 4 (Ultimate): Void Hook — latch onto thin air at current tip position
                    state.setGrounded(true);
                    state.setAnchorPos(desiredTip);
                    state.setAnchorNormal(new Vec3(0.0, 1.0, 0.0));
                    state.setAnchorBlockPos(null);
                    state.setAnchorSurfaceType(HammerState.SurfaceType.VOID);

                    float absAngVel = Math.abs(angularVel);
                    if (absAngVel > 0.01F) {
                        state.setImpactAngularSpeed(absAngVel);
                        state.setImpactBoostTicks(HammeringupConfig.IMPACT_BOOST_WINDOW_TICKS.get());
                    }
                    state.setArmAngle(candidateArmAngle);
                    state.setEffectiveLength(currLen);
                    finalTipPos = desiredTip;

                    HammerSoundHelper.playVoidHook(player, desiredTip);
                    HammerParticleHelper.spawnVoidHook(player, desiredTip);
                    HammerAdvancements.grant(player, HammerAdvancements.VOID_HOOK);
                } else {
                    state.setArmAngle(candidateArmAngle);
                    state.setEffectiveLength(currLen);
                }
            }
        } else {
            Vec3 anchor = state.getAnchorPos();
            double breakMargin = HammeringupConfig.ANCHOR_BREAK_MARGIN.get();
            boolean shouldRelease = false;
            boolean detachedClimbableBySpace = false;
            boolean applyClimbableCooldown = false;

            if (anchor == null || pivot.distanceTo(anchor) > maxLen + breakMargin) {
                shouldRelease = true;
            } else if (state.isAnchorClimbable()) {
                if (ridingBoat || !HammerCollision.isAnchorStillValid(
                        player.level(), player, anchor, HammerState.SurfaceType.CLIMBABLE, false, false)) {
                    shouldRelease = true;
                } else if (extendHeld) {
                    shouldRelease = true;
                    detachedClimbableBySpace = true;
                    applyClimbableCooldown = true;
                } else if (Math.abs(angularVel) > 0.01F) {
                    state.addClimbableSwingAccum(Math.abs(angularVel));
                    if (state.getClimbableSwingAccum() >= HammeringupConfig.CLIMBABLE_SWING_RELEASE_ANGLE.get().floatValue()) {
                        shouldRelease = true;
                        applyClimbableCooldown = true;
                    }
                } else {
                    state.decayClimbableSwingAccum(0.8F);
                }
            } else if (state.isAnchorVoid()) {
                // Release Void Anchor as soon as Space, Shift, and click inputs are released
                if (!tier.canVoidHook() || (!extendHeld && !retractHeld && !rotFwd && !rotBack)) {
                    shouldRelease = true;
                }
            } else if (!HammerCollision.isAnchorStillValid(
                    player.level(), player, anchor, state.getAnchorSurfaceType(), includeWater, includeLava
            ) || ((state.isAnchorWater() || state.isAnchorLava()) && pivot.y < anchor.y - 0.15)) {
                shouldRelease = true;
            } else {
                boolean includeFluids = includeWater || includeLava;
                BlockHitResult shaftHit = HammerCollision.clip(player.level(), player, pivot, desiredTip, includeFluids);
                double hookRadius = HammeringupConfig.TIP_HOOK_RADIUS.get() + extraGrip;
                boolean tipTouching = HammerCollision.hasSolidNear(player.level(), player, desiredTip, hookRadius)
                        || (includeWater && HammerCollision.isWaterAt(player.level(), desiredTip))
                        || (includeLava && HammerCollision.isLavaAt(player.level(), desiredTip));
                boolean retractingUpperHook = lengthDelta < -0.001F
                        && state.getAnchorSurfaceType() == HammerState.SurfaceType.SOLID
                        && anchor.y > pivot.y - 0.15
                        && pivot.distanceTo(anchor) > Math.min(baseLen * 0.45, Math.max(minLen, HammeringupConfig.SHIFT_RETRACT_MIN_PULL_DISTANCE.get()));

                if (shaftHit.getType() == HitResult.Type.MISS && !tipTouching && !retractingUpperHook) {
                    shouldRelease = true;
                }
            }

            if (shouldRelease) {
                Vec3 releasedAnchor = anchor;
                state.clearAnchor();
                state.setArmAngle(candidateArmAngle);
                state.setEffectiveLength(currLen);
                if (applyClimbableCooldown) {
                    state.setClimbableCooldownTicks(HammeringupConfig.CLIMBABLE_LATCH_COOLDOWN_TICKS.get());
                }
                if (detachedClimbableBySpace && releasedAnchor != null) {
                    HammerPhysics.applyClimbableDetachPush(player, pivot, releasedAnchor);
                }
            } else {
                state.setArmAngle(HammerMath.projectArmAngle(state.getPlaneYaw(), pivot, anchor));
                state.setEffectiveLength((float) Math.min(maxLen + breakMargin, pivot.distanceTo(anchor)));
                finalTipPos = anchor;
            }
        }

        // 5. Boat 3D physics (water & land) OR normal player hammer/water physics
        if (ridingBoat && player.getVehicle() instanceof Boat boat) {
            HammerBoatPhysics.applyBoatPhysics(player, boat, state, pivot, prevArmAngle, candidateArmAngle, lengthDelta);
        } else if (!player.isPassenger()) {
            HammerPhysics.applyPhysics(player, state, pivot, prevArmAngle, candidateArmAngle, lengthDelta, inWater);
        }

        // 6. Melee combat sweep (server-side only, tier-scaled damage)
        if (holdingHammer) {
            HammerCombat.checkAndAttack(player, state, prevTipPos, finalTipPos);
        }

        // 7. Dropped item hooking & retrieval at hammer tip (server-side only)
        HammerItemPickup.tick(player, state, prevTipPos, finalTipPos, holdingHammer, lengthDelta);

        state.setPrevTipPos(finalTipPos);
    }
}
