package kurozato.hammeringup.data;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class HammerMath {
    private static final double SHOULDER_OFFSET_FROM_EYE = -0.22;

    private HammerMath() {
    }

    public static Vec3 getShoulderPivot(Player player, float partialTick) {
        return player.getEyePosition(partialTick).add(0.0, SHOULDER_OFFSET_FROM_EYE, 0.0);
    }

    /**
     * Direction unit vector of the hammer arm in world space.
     * armAngle = 0 deg: straight ahead along planeYaw
     * armAngle = 90 deg: straight down (-Y)
     * armAngle = 180 deg: straight behind
     * armAngle = 270 deg: straight up (+Y)
     * Increasing armAngle rotates forward/downward (front swing).
     */
    public static Vec3 getHammerDirection(float planeYawDeg, float armAngleDeg) {
        double yawRad = Math.toRadians(planeYawDeg);
        double armRad = Math.toRadians(armAngleDeg);
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double cosA = Math.cos(armRad);
        double sinA = Math.sin(armRad);
        return new Vec3(forwardX * cosA, -sinA, forwardZ * cosA);
    }

    public static Vec3 getHammerTip(Player player, float planeYawDeg, float armAngleDeg, float length, float partialTick) {
        Vec3 pivot = getShoulderPivot(player, partialTick);
        Vec3 dir = getHammerDirection(planeYawDeg, armAngleDeg);
        return pivot.add(dir.scale(length));
    }

    public static float lerpAngle(float partialTick, float prevDeg, float currDeg) {
        return Mth.rotLerp(partialTick, prevDeg, currDeg);
    }

    /**
     * Projects a world-space vector (target - pivot) into the hammer's vertical rotation plane
     * defined by planeYawDeg and returns the corresponding armAngle in [0, 360).
     */
    public static float projectArmAngle(float planeYawDeg, Vec3 pivot, Vec3 target) {
        Vec3 delta = target.subtract(pivot);
        double yawRad = Math.toRadians(planeYawDeg);
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double forwardProj = delta.x * forwardX + delta.z * forwardZ;
        double downProj = -delta.y;
        return Mth.positiveModulo((float) Math.toDegrees(Math.atan2(downProj, forwardProj)), 360.0F);
    }

    /**
     * Base yaw-follow speed in degrees/tick:
     * At multiplier 1.0, catches up 180 deg in the exact time required for a 180 deg hammer half-rotation.
     * Since half-rotation time T = 180 / baseAngularSpeed, speed = 180 / T = baseAngularSpeed.
     */
    public static float computeYawFollowSpeedDegPerTick(float baseAngularSpeedDegPerTick, float followMultiplier) {
        float halfTurnTicks = 180.0F / Math.max(0.001F, baseAngularSpeedDegPerTick);
        float baseFollowSpeed = 180.0F / halfTurnTicks;
        return baseFollowSpeed * followMultiplier;
    }
}
