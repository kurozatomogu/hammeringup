package kurozato.hammeringup.network;

import kurozato.hammeringup.client.ClientPacketHandler;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class S2CHammerStateSyncPacket {
    private static final int FLAG_POT_MODE = 1;
    private static final int FLAG_EXTENDING = 1 << 1;
    private static final int FLAG_GROUNDED = 1 << 2;
    private static final int FLAG_FORCE_SNAP = 1 << 3;
    private static final int FLAG_HAS_ANCHOR = 1 << 4;
    private static final int FLAG_RETRACTING = 1 << 5;

    public final int entityId;
    public final boolean potModeEnabled;
    public final HammerTier tier;
    public final float planeYaw;
    public final float armAngle;
    public final float angularVelocity;
    public final float currentLength;
    public final float effectiveLength;
    public final boolean isExtending;
    public final boolean isRetracting;
    public final boolean isGrounded;
    public final boolean forceSnap;
    public final HammerState.SurfaceType surfaceType;
    @Nullable
    public final Vec3 anchorPos;

    public S2CHammerStateSyncPacket(
            int entityId,
            boolean potModeEnabled,
            HammerTier tier,
            float planeYaw,
            float armAngle,
            float angularVelocity,
            float currentLength,
            float effectiveLength,
            boolean isExtending,
            boolean isRetracting,
            boolean isGrounded,
            boolean forceSnap,
            HammerState.SurfaceType surfaceType,
            @Nullable Vec3 anchorPos
    ) {
        this.entityId = entityId;
        this.potModeEnabled = potModeEnabled;
        this.tier = tier;
        this.planeYaw = planeYaw;
        this.armAngle = armAngle;
        this.angularVelocity = angularVelocity;
        this.currentLength = currentLength;
        this.effectiveLength = effectiveLength;
        this.isExtending = isExtending;
        this.isRetracting = isRetracting;
        this.isGrounded = isGrounded;
        this.forceSnap = forceSnap;
        this.surfaceType = surfaceType;
        this.anchorPos = anchorPos;
    }

    public static S2CHammerStateSyncPacket fromState(int entityId, HammerState state, boolean forceSnap) {
        return new S2CHammerStateSyncPacket(
                entityId,
                state.isPotModeEnabled(),
                state.getTier(),
                state.getPlaneYaw(),
                state.getArmAngle(),
                state.getAngularVelocity(),
                state.getCurrentLength(),
                state.getEffectiveLength(),
                state.isExtending(),
                state.isRetracting(),
                state.isGrounded(),
                forceSnap,
                state.getAnchorSurfaceType(),
                state.isGrounded() ? state.getAnchorPos() : null
        );
    }

    public static void encode(S2CHammerStateSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        int flags = 0;
        if (msg.potModeEnabled) flags |= FLAG_POT_MODE;
        if (msg.isExtending) flags |= FLAG_EXTENDING;
        if (msg.isRetracting) flags |= FLAG_RETRACTING;
        if (msg.isGrounded) flags |= FLAG_GROUNDED;
        if (msg.forceSnap) flags |= FLAG_FORCE_SNAP;
        if (msg.anchorPos != null) flags |= FLAG_HAS_ANCHOR;
        buf.writeByte(flags);
        buf.writeByte(msg.tier.getLevel());
        buf.writeByte(msg.surfaceType.ordinal());
        buf.writeFloat(msg.planeYaw);
        buf.writeFloat(msg.armAngle);
        buf.writeFloat(msg.angularVelocity);
        buf.writeFloat(msg.currentLength);
        buf.writeFloat(msg.effectiveLength);
        if (msg.anchorPos != null) {
            buf.writeDouble(msg.anchorPos.x);
            buf.writeDouble(msg.anchorPos.y);
            buf.writeDouble(msg.anchorPos.z);
        }
    }

    public static S2CHammerStateSyncPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int flags = buf.readByte();
        HammerTier tier = HammerTier.fromLevel(buf.readByte());
        int surfaceOrd = buf.readByte();
        HammerState.SurfaceType[] surfaceTypes = HammerState.SurfaceType.values();
        HammerState.SurfaceType surfaceType = (surfaceOrd >= 0 && surfaceOrd < surfaceTypes.length)
                ? surfaceTypes[surfaceOrd]
                : HammerState.SurfaceType.SOLID;
        float planeYaw = buf.readFloat();
        float armAngle = buf.readFloat();
        float angularVelocity = buf.readFloat();
        float currentLength = buf.readFloat();
        float effectiveLength = buf.readFloat();
        Vec3 anchorPos = null;
        if ((flags & FLAG_HAS_ANCHOR) != 0) {
            anchorPos = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        }
        return new S2CHammerStateSyncPacket(
                entityId,
                (flags & FLAG_POT_MODE) != 0,
                tier,
                planeYaw,
                armAngle,
                angularVelocity,
                currentLength,
                effectiveLength,
                (flags & FLAG_EXTENDING) != 0,
                (flags & FLAG_RETRACTING) != 0,
                (flags & FLAG_GROUNDED) != 0,
                (flags & FLAG_FORCE_SNAP) != 0,
                surfaceType,
                anchorPos
        );
    }

    public static void handle(S2CHammerStateSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleStateSync(msg)));
        ctx.setPacketHandled(true);
    }
}
