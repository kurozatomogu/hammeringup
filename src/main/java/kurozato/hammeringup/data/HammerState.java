package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class HammerState {
    public enum SurfaceType {
        SOLID,
        WATER,
        LAVA,
        VOID,
        CLIMBABLE
    }

    private boolean potModeEnabled = true;
    private HammerTier tier = HammerTier.STONE;

    private float planeYaw = 0.0F;
    private float armAngle = 45.0F;
    private float angularVelocity = 0.0F;
    private float currentLength = 2.5F;
    private float effectiveLength = 2.5F;
    private boolean isExtending = false;
    private boolean isRetracting = false;
    private boolean isGrounded = false;
    @Nullable
    private Vec3 anchorPos = null;
    private Vec3 anchorNormal = new Vec3(0.0, 1.0, 0.0);
    @Nullable
    private BlockPos anchorBlockPos = null;
    private SurfaceType anchorSurfaceType = SurfaceType.SOLID;

    // Interpolation snapshots for smooth rendering
    private float prevPlaneYaw = 0.0F;
    private float prevArmAngle = 45.0F;
    private float prevCurrentLength = 2.5F;
    private float prevEffectiveLength = 2.5F;
    @Nullable
    private Vec3 prevTipPos = null;

    // Transient input & boost state
    private boolean rotateForwardInput = false;
    private boolean rotateBackwardInput = false;
    private boolean extendInput = false;
    private boolean retractInput = false;
    private int retractBoostTicks = 0;
    private float impactAngularSpeed = 0.0F;
    private int impactBoostTicks = 0;
    private float recentPeakAngularSpeed = 0.0F;
    private int recentPeakDecayTicks = 0;
    private int pogoSoundCooldownTicks = 0;
    private int paddleSoundCooldownTicks = 0;
    private int climbableCooldownTicks = 0;
    private float climbableSwingAccum = 0.0F;
    private final Map<Integer, Integer> hookedItems = new HashMap<>();
    private boolean initialized = false;

    public boolean isPotModeEnabled() {
        return potModeEnabled;
    }

    public void setPotModeEnabled(boolean potModeEnabled) {
        this.potModeEnabled = potModeEnabled;
    }

    public HammerTier getTier() {
        return tier;
    }

    public void setTier(HammerTier tier) {
        this.tier = tier != null ? tier : HammerTier.STONE;
    }

    public float getPlaneYaw() {
        return planeYaw;
    }

    public void setPlaneYaw(float planeYaw) {
        this.planeYaw = planeYaw;
    }

    public float getArmAngle() {
        return armAngle;
    }

    public void setArmAngle(float armAngle) {
        this.armAngle = armAngle;
    }

    public float getAngularVelocity() {
        return angularVelocity;
    }

    public void setAngularVelocity(float angularVelocity) {
        this.angularVelocity = angularVelocity;
    }

    public float getCurrentLength() {
        return currentLength;
    }

    public void setCurrentLength(float currentLength) {
        this.currentLength = currentLength;
    }

    public float getEffectiveLength() {
        return effectiveLength;
    }

    public void setEffectiveLength(float effectiveLength) {
        this.effectiveLength = effectiveLength;
    }

    public boolean isExtending() {
        return isExtending;
    }

    public void setExtending(boolean extending) {
        isExtending = extending;
    }

    public boolean isRetracting() {
        return isRetracting;
    }

    public void setRetracting(boolean retracting) {
        isRetracting = retracting;
    }

    public boolean isGrounded() {
        return isGrounded;
    }

    public void setGrounded(boolean grounded) {
        isGrounded = grounded;
        if (!grounded) {
            this.anchorPos = null;
        }
    }

    @Nullable
    public Vec3 getAnchorPos() {
        return anchorPos;
    }

    public void setAnchorPos(@Nullable Vec3 anchorPos) {
        this.anchorPos = anchorPos;
    }

    public Vec3 getAnchorNormal() {
        return anchorNormal;
    }

    public void setAnchorNormal(Vec3 anchorNormal) {
        this.anchorNormal = anchorNormal != null && anchorNormal.lengthSqr() > 1.0e-6
                ? anchorNormal.normalize()
                : new Vec3(0.0, 1.0, 0.0);
    }

    @Nullable
    public BlockPos getAnchorBlockPos() {
        return anchorBlockPos;
    }

    public void setAnchorBlockPos(@Nullable BlockPos anchorBlockPos) {
        this.anchorBlockPos = anchorBlockPos;
    }

    public SurfaceType getAnchorSurfaceType() {
        return anchorSurfaceType;
    }

    public void setAnchorSurfaceType(SurfaceType anchorSurfaceType) {
        this.anchorSurfaceType = anchorSurfaceType != null ? anchorSurfaceType : SurfaceType.SOLID;
    }

    public boolean isAnchorWater() {
        return isGrounded && anchorSurfaceType == SurfaceType.WATER;
    }

    public boolean isAnchorLava() {
        return isGrounded && anchorSurfaceType == SurfaceType.LAVA;
    }

    public boolean isAnchorVoid() {
        return isGrounded && anchorSurfaceType == SurfaceType.VOID;
    }

    public boolean isAnchorClimbable() {
        return isGrounded && anchorSurfaceType == SurfaceType.CLIMBABLE;
    }

    public int getClimbableCooldownTicks() {
        return climbableCooldownTicks;
    }

    public void setClimbableCooldownTicks(int ticks) {
        this.climbableCooldownTicks = Math.max(0, ticks);
    }

    public void tickClimbableCooldown() {
        if (this.climbableCooldownTicks > 0) {
            this.climbableCooldownTicks--;
        }
    }

    public float getClimbableSwingAccum() {
        return climbableSwingAccum;
    }

    public void addClimbableSwingAccum(float degrees) {
        this.climbableSwingAccum += Math.max(0.0F, degrees);
    }

    public void decayClimbableSwingAccum(float factor) {
        this.climbableSwingAccum *= factor;
        if (this.climbableSwingAccum < 0.5F) {
            this.climbableSwingAccum = 0.0F;
        }
    }

    public void resetClimbableSwingAccum() {
        this.climbableSwingAccum = 0.0F;
    }

    public void clearAnchor() {
        this.isGrounded = false;
        this.anchorPos = null;
        this.anchorBlockPos = null;
        this.anchorSurfaceType = SurfaceType.SOLID;
        this.climbableSwingAccum = 0.0F;
    }

    public float getPrevPlaneYaw() {
        return prevPlaneYaw;
    }

    public float getPrevArmAngle() {
        return prevArmAngle;
    }

    public float getPrevLength() {
        return prevCurrentLength;
    }

    public float getPrevCurrentLength() {
        return prevCurrentLength;
    }

    public float getPrevEffectiveLength() {
        return prevEffectiveLength;
    }

    @Nullable
    public Vec3 getPrevTipPos() {
        return prevTipPos;
    }

    public void setPrevTipPos(@Nullable Vec3 prevTipPos) {
        this.prevTipPos = prevTipPos;
    }

    public void snapshotPrevious() {
        this.prevPlaneYaw = this.planeYaw;
        this.prevArmAngle = this.armAngle;
        this.prevCurrentLength = this.currentLength;
        this.prevEffectiveLength = this.effectiveLength;
    }

    public void snapInterpolationToCurrent() {
        this.prevPlaneYaw = this.planeYaw;
        this.prevArmAngle = this.armAngle;
        this.prevCurrentLength = this.currentLength;
        this.prevEffectiveLength = this.effectiveLength;
    }

    public float getImpactAngularSpeed() {
        return impactAngularSpeed;
    }

    public void setImpactAngularSpeed(float impactAngularSpeed) {
        this.impactAngularSpeed = Math.max(0.0F, impactAngularSpeed);
    }

    public int getImpactBoostTicks() {
        return impactBoostTicks;
    }

    public void setImpactBoostTicks(int impactBoostTicks) {
        this.impactBoostTicks = Math.max(0, impactBoostTicks);
    }

    public float getRecentPeakAngularSpeed() {
        return recentPeakAngularSpeed;
    }

    public void updateRecentPeakAngularSpeed(float absAngularSpeed, int windowTicks) {
        if (absAngularSpeed >= this.recentPeakAngularSpeed) {
            this.recentPeakAngularSpeed = absAngularSpeed;
            this.recentPeakDecayTicks = Math.max(1, windowTicks);
        } else if (this.recentPeakDecayTicks > 0) {
            this.recentPeakDecayTicks--;
        } else {
            this.recentPeakAngularSpeed *= 0.72F;
            if (this.recentPeakAngularSpeed < 0.05F) {
                this.recentPeakAngularSpeed = 0.0F;
            }
        }
    }

    public void resetMomentumState() {
        this.recentPeakAngularSpeed = 0.0F;
        this.recentPeakDecayTicks = 0;
        this.impactAngularSpeed = 0.0F;
        this.impactBoostTicks = 0;
    }

    public int getPogoSoundCooldownTicks() {
        return pogoSoundCooldownTicks;
    }

    public void setPogoSoundCooldownTicks(int ticks) {
        this.pogoSoundCooldownTicks = Math.max(0, ticks);
    }

    public int getPaddleSoundCooldownTicks() {
        return paddleSoundCooldownTicks;
    }

    public void setPaddleSoundCooldownTicks(int ticks) {
        this.paddleSoundCooldownTicks = Math.max(0, ticks);
    }

    public void tickSoundCooldowns() {
        if (this.pogoSoundCooldownTicks > 0) {
            this.pogoSoundCooldownTicks--;
        }
        if (this.paddleSoundCooldownTicks > 0) {
            this.paddleSoundCooldownTicks--;
        }
    }

    public Map<Integer, Integer> getHookedItems() {
        return hookedItems;
    }

    public boolean hasHookedItems() {
        return !hookedItems.isEmpty();
    }

    public boolean isRotateForwardInput() {
        return rotateForwardInput;
    }

    public boolean isRotateBackwardInput() {
        return rotateBackwardInput;
    }

    public boolean isExtendInput() {
        return extendInput;
    }

    public boolean isRetractInput() {
        return retractInput;
    }

    public void setInputs(boolean rotateForward, boolean rotateBackward, boolean extend, boolean retract) {
        this.rotateForwardInput = rotateForward;
        this.rotateBackwardInput = rotateBackward;
        this.extendInput = extend;
        this.retractInput = retract;
    }

    public void clearInputs() {
        this.rotateForwardInput = false;
        this.rotateBackwardInput = false;
        this.extendInput = false;
        this.retractInput = false;
    }

    public int getRetractBoostTicks() {
        return retractBoostTicks;
    }

    public void setRetractBoostTicks(int retractBoostTicks) {
        this.retractBoostTicks = Math.max(0, retractBoostTicks);
    }

    public boolean isRetractBoostActive() {
        return !isGrounded && retractBoostTicks > 0;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
    }

    public void copyFrom(HammerState other) {
        this.potModeEnabled = other.potModeEnabled;
        this.tier = other.tier;
        this.planeYaw = other.planeYaw;
        this.armAngle = other.armAngle;
        this.angularVelocity = other.angularVelocity;
        this.currentLength = other.currentLength;
        this.effectiveLength = other.effectiveLength;
        this.isExtending = other.isExtending;
        this.isRetracting = other.isRetracting;
        this.isGrounded = false;
        this.anchorPos = null;
        this.anchorBlockPos = null;
        this.anchorSurfaceType = SurfaceType.SOLID;
        this.climbableSwingAccum = 0.0F;
        this.prevPlaneYaw = other.planeYaw;
        this.prevArmAngle = other.armAngle;
        this.prevCurrentLength = other.currentLength;
        this.prevEffectiveLength = other.effectiveLength;
        this.prevTipPos = null;
        this.initialized = other.initialized;
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("PotModeEnabled", potModeEnabled);
        tag.putInt("HammerTier", tier.getLevel());
        tag.putFloat("PlaneYaw", planeYaw);
        tag.putFloat("ArmAngle", armAngle);
        tag.putFloat("AngularVelocity", angularVelocity);
        tag.putFloat("CurrentLength", currentLength);
        tag.putBoolean("IsExtending", isExtending);
        tag.putBoolean("IsRetracting", isRetracting);
        tag.putBoolean("IsGrounded", isGrounded);
        tag.putBoolean("Initialized", initialized);
        return tag;
    }

    public void loadNBT(CompoundTag tag) {
        this.potModeEnabled = !tag.contains("PotModeEnabled") || tag.getBoolean("PotModeEnabled");
        this.tier = tag.contains("HammerTier") ? HammerTier.fromLevel(tag.getInt("HammerTier")) : HammerTier.STONE;
        this.planeYaw = tag.getFloat("PlaneYaw");
        this.armAngle = tag.contains("ArmAngle") ? tag.getFloat("ArmAngle") : 45.0F;
        this.angularVelocity = tag.getFloat("AngularVelocity");
        float defaultLen = HammeringupConfig.BASE_LENGTH.get().floatValue();
        this.currentLength = tag.contains("CurrentLength") ? tag.getFloat("CurrentLength") : defaultLen;
        this.effectiveLength = this.currentLength;
        this.isExtending = tag.getBoolean("IsExtending");
        this.isRetracting = tag.getBoolean("IsRetracting");
        this.isGrounded = tag.getBoolean("IsGrounded");
        this.initialized = tag.getBoolean("Initialized");
        snapInterpolationToCurrent();
    }
}
