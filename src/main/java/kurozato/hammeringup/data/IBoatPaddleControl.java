package kurozato.hammeringup.data;

/**
 * Mixin-backed bridge on Boat for smooth vanilla-aligned yaw torque and submersion checks.
 */
public interface IBoatPaddleControl {
    void hammeringup$addPaddleYaw(float yawDelta);

    boolean hammeringup$isSubmerged();
}
