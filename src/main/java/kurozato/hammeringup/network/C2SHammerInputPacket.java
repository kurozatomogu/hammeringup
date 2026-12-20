package kurozato.hammeringup.network;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SHammerInputPacket {
    private static final int FLAG_ROTATE_FORWARD = 1;
    private static final int FLAG_ROTATE_BACKWARD = 1 << 1;
    private static final int FLAG_EXTEND = 1 << 2;
    private static final int FLAG_RETRACT = 1 << 3;

    private final boolean rotateForward;
    private final boolean rotateBackward;
    private final boolean extend;
    private final boolean retract;

    public C2SHammerInputPacket(boolean rotateForward, boolean rotateBackward, boolean extend, boolean retract) {
        this.rotateForward = rotateForward;
        this.rotateBackward = rotateBackward;
        this.extend = extend;
        this.retract = retract;
    }

    public static void encode(C2SHammerInputPacket msg, FriendlyByteBuf buf) {
        int flags = 0;
        if (msg.rotateForward) flags |= FLAG_ROTATE_FORWARD;
        if (msg.rotateBackward) flags |= FLAG_ROTATE_BACKWARD;
        if (msg.extend) flags |= FLAG_EXTEND;
        if (msg.retract) flags |= FLAG_RETRACT;
        buf.writeByte(flags);
    }

    public static C2SHammerInputPacket decode(FriendlyByteBuf buf) {
        int flags = buf.readByte();
        return new C2SHammerInputPacket(
                (flags & FLAG_ROTATE_FORWARD) != 0,
                (flags & FLAG_ROTATE_BACKWARD) != 0,
                (flags & FLAG_EXTEND) != 0,
                (flags & FLAG_RETRACT) != 0
        );
    }

    public static void handle(C2SHammerInputPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            HammerState state = HammerStateHelper.getStateOrNull(player);
            if (state == null) {
                return;
            }
            if (HammerStateHelper.isPotModeActive(player, state) && HammerStateHelper.isHoldingHammer(player)) {
                // Never allow hammer retract input while riding a vehicle (preserve vanilla dismount)
                boolean safeRetract = msg.retract && !player.isPassenger();
                state.setInputs(msg.rotateForward, msg.rotateBackward, msg.extend, safeRetract);
            } else {
                state.clearInputs();
            }
        });
        ctx.setPacketHandled(true);
    }
}
