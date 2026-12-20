package kurozato.hammeringup.client;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.network.S2CHammerStateSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class ClientPacketHandler {
    // Thresholds above normal 1-2 tick prediction drift so local client prediction never stutters/rewinds
    private static final float LOCAL_YAW_RECONCILE_THRESHOLD = 35.0F;
    private static final float LOCAL_ANGLE_RECONCILE_THRESHOLD = 50.0F;
    private static final float LOCAL_LENGTH_RECONCILE_THRESHOLD = 1.2F;
    private static final float LOCAL_RECONCILE_LERP = 0.30F;

    private static final float LOCAL_YAW_HARD_SNAP_THRESHOLD = 120.0F;
    private static final float LOCAL_ANGLE_HARD_SNAP_THRESHOLD = 140.0F;
    private static final float LOCAL_LENGTH_HARD_SNAP_THRESHOLD = 3.0F;

    private static final float REMOTE_YAW_HARD_SNAP_THRESHOLD = 140.0F;
    private static final float REMOTE_ANGLE_HARD_SNAP_THRESHOLD = 140.0F;
    private static final float REMOTE_LENGTH_HARD_SNAP_THRESHOLD = 2.5F;

    private static final Map<Integer, S2CHammerStateSyncPacket> PENDING_REMOTE_SYNCS = new HashMap<>();
    @Nullable
    private static S2CHammerStateSyncPacket pendingLocalSync = null;

    private ClientPacketHandler() {
    }

    public static void reset() {
        PENDING_REMOTE_SYNCS.clear();
        pendingLocalSync = null;
    }

    public static void handleStateSync(S2CHammerStateSyncPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(msg.entityId);
        if (!(entity instanceof Player player)) {
            return;
        }
        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state == null) {
            return;
        }

        boolean wasPotMode = state.isPotModeEnabled();
        boolean wasInitialized = state.isInitialized();
        state.setPotModeEnabled(msg.potModeEnabled);
        state.setTier(msg.tier);

        boolean needsImmediateSnap = msg.forceSnap || !wasInitialized || wasPotMode != msg.potModeEnabled;
        boolean isLocal = player == mc.player;

        if (needsImmediateSnap) {
            applyFullState(state, msg);
            state.snapInterpolationToCurrent();
            if (isLocal) {
                pendingLocalSync = null;
            } else {
                PENDING_REMOTE_SYNCS.remove(msg.entityId);
            }
            return;
        }

        if (isLocal) {
            // Defer reconciliation to client tick boundary to avoid mid-frame jumps
            pendingLocalSync = msg;
        } else {
            // Defer remote updates to client tick boundary so prev* -> current* interpolates cleanly across frames
            PENDING_REMOTE_SYNCS.put(msg.entityId, msg);
        }
    }

    /**
     * Called once per client tick AFTER HammerSimulation.tick(player, state) for the local player.
     * Because snapshotPrevious() already ran, gentle corrections remain 100% smooth across partialTick.
     */
    public static void applyPendingLocalReconcile(Player player, HammerState state) {
        S2CHammerStateSyncPacket msg = pendingLocalSync;
        if (msg == null) {
            return;
        }
        pendingLocalSync = null;

        if (msg.entityId != player.getId()) {
            return;
        }

        boolean snapped = false;

        float yawDiff = Mth.wrapDegrees(msg.planeYaw - state.getPlaneYaw());
        float absYawDiff = Math.abs(yawDiff);
        if (absYawDiff > LOCAL_YAW_HARD_SNAP_THRESHOLD) {
            state.setPlaneYaw(msg.planeYaw);
            snapped = true;
        } else if (absYawDiff > LOCAL_YAW_RECONCILE_THRESHOLD) {
            state.setPlaneYaw(Mth.wrapDegrees(state.getPlaneYaw() + yawDiff * LOCAL_RECONCILE_LERP));
        }

        float angleDiff = Mth.wrapDegrees(msg.armAngle - state.getArmAngle());
        float absAngleDiff = Math.abs(angleDiff);
        if (absAngleDiff > LOCAL_ANGLE_HARD_SNAP_THRESHOLD) {
            state.setArmAngle(msg.armAngle);
            snapped = true;
        } else if (absAngleDiff > LOCAL_ANGLE_RECONCILE_THRESHOLD) {
            state.setArmAngle(Mth.positiveModulo(state.getArmAngle() + angleDiff * LOCAL_RECONCILE_LERP, 360.0F));
        }

        float lenDiff = msg.currentLength - state.getCurrentLength();
        float absLenDiff = Math.abs(lenDiff);
        if (absLenDiff > LOCAL_LENGTH_HARD_SNAP_THRESHOLD) {
            state.setCurrentLength(msg.currentLength);
            state.setEffectiveLength(msg.effectiveLength);
            snapped = true;
        } else if (absLenDiff > LOCAL_LENGTH_RECONCILE_THRESHOLD) {
            state.setCurrentLength(state.getCurrentLength() + lenDiff * LOCAL_RECONCILE_LERP);
            float effDiff = msg.effectiveLength - state.getEffectiveLength();
            state.setEffectiveLength(state.getEffectiveLength() + effDiff * LOCAL_RECONCILE_LERP);
        }

        if (snapped) {
            state.snapInterpolationToCurrent();
        }
    }

    /**
     * Called once per client tick for all remote players so their prev* snapshots advance cleanly
     * and stop oscillating once packets settle.
     */
    public static void applyPendingRemoteSyncs(Level level, Player localPlayer) {
        for (Player player : level.players()) {
            if (player == localPlayer) {
                continue;
            }
            HammerState state = HammerStateHelper.getStateOrNull(player);
            if (state == null) {
                continue;
            }

            state.snapshotPrevious();

            S2CHammerStateSyncPacket msg = PENDING_REMOTE_SYNCS.remove(player.getId());
            if (msg == null) {
                continue;
            }

            boolean hardSnap = Math.abs(Mth.wrapDegrees(msg.planeYaw - state.getPlaneYaw())) > REMOTE_YAW_HARD_SNAP_THRESHOLD
                    || Math.abs(Mth.wrapDegrees(msg.armAngle - state.getArmAngle())) > REMOTE_ANGLE_HARD_SNAP_THRESHOLD
                    || Math.abs(msg.currentLength - state.getCurrentLength()) > REMOTE_LENGTH_HARD_SNAP_THRESHOLD;

            applyFullState(state, msg);
            if (hardSnap) {
                state.snapInterpolationToCurrent();
            }
        }

        // Drop stale entries for players that are no longer present in the level
        PENDING_REMOTE_SYNCS.keySet().removeIf(id -> !(level.getEntity(id) instanceof Player));
    }

    private static void applyFullState(HammerState state, S2CHammerStateSyncPacket msg) {
        state.setPlaneYaw(msg.planeYaw);
        state.setArmAngle(msg.armAngle);
        state.setAngularVelocity(msg.angularVelocity);
        state.setCurrentLength(msg.currentLength);
        state.setEffectiveLength(msg.effectiveLength);
        state.setExtending(msg.isExtending);
        state.setRetracting(msg.isRetracting);
        state.setGrounded(msg.isGrounded);
        state.setAnchorSurfaceType(msg.surfaceType);
        state.setAnchorPos(msg.anchorPos);
        state.setInitialized(true);
    }
}
