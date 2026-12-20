package kurozato.hammeringup.input;

import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.client.ClientPacketHandler;
import kurozato.hammeringup.data.HammerSimulation;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.network.C2SHammerInputPacket;
import kurozato.hammeringup.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Hammeringup.MODID, value = Dist.CLIENT)
public final class HammerClientInputHandler {
    private static final double TELEPORT_SNAP_DISTANCE_SQR = 64.0;

    private static boolean lastRotateForward = false;
    private static boolean lastRotateBackward = false;
    private static boolean lastExtend = false;
    private static boolean lastRetract = false;
    private static int lastLocalPlayerId = -1;
    private static ResourceKey<Level> lastDimension = null;
    private static boolean lastPotActive = false;

    private HammerClientInputHandler() {
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        lastRotateForward = false;
        lastRotateBackward = false;
        lastExtend = false;
        lastRetract = false;
        lastLocalPlayerId = -1;
        lastDimension = null;
        lastPotActive = false;
        ClientPacketHandler.reset();
    }

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!HammerStateHelper.isPotModeActive(player)) {
            return;
        }

        Input input = event.getInput();
        // Cancel normal horizontal movement (WASD)
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;

        // Allow vertical climbing/descending input only on climbables (ladders, vines, scaffolding)
        // Otherwise cancel normal jump and upward swimming; keep shiftKeyDown for dismount & shift-place
        if (!player.onClimbable()) {
            input.jumping = false;
        }

        // Disable sprinting
        player.setSprinting(false);
    }

    @SubscribeEvent
    public static void onInteractionKeyMappingTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        if (HammerStateHelper.isPotModeActive(player) && HammerStateHelper.isHoldingHammer(player)) {
            if (event.isAttack() || event.isUseItem()) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) {
            return;
        }

        boolean potActive = HammerStateHelper.isPotModeActive(player);
        // Dismiss vanilla WASD movement tutorial so it never stays stuck in pot mode
        if (potActive && mc.options.tutorialStep == TutorialSteps.MOVEMENT) {
            mc.getTutorial().setStep(TutorialSteps.NONE);
        }
        boolean holdingHammer = HammerStateHelper.isHoldingHammer(player);
        boolean allowInput = mc.screen == null && potActive && holdingHammer;

        boolean rotFwd = allowInput && mc.options.keyUse.isDown();
        boolean rotBack = allowInput && mc.options.keyAttack.isDown();
        boolean extend = allowInput && mc.options.keyJump.isDown();
        // Vehicle priority: never retract while riding so vanilla Shift dismount always works cleanly
        boolean retract = allowInput && !player.isPassenger() && mc.options.keyShift.isDown();

        if (rotFwd != lastRotateForward || rotBack != lastRotateBackward || extend != lastExtend || retract != lastRetract) {
            lastRotateForward = rotFwd;
            lastRotateBackward = rotBack;
            lastExtend = extend;
            lastRetract = retract;
            NetworkHandler.CHANNEL.sendToServer(new C2SHammerInputPacket(rotFwd, rotBack, extend, retract));
        }

        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state != null) {
            double dx = player.getX() - player.xo;
            double dy = player.getY() - player.yo;
            double dz = player.getZ() - player.zo;
            boolean teleported = (dx * dx + dy * dy + dz * dz) > TELEPORT_SNAP_DISTANCE_SQR;
            boolean switchedPlayer = lastLocalPlayerId != player.getId();
            ResourceKey<Level> dimension = mc.level.dimension();
            boolean changedDimension = lastDimension != null && !lastDimension.equals(dimension);
            boolean toggledPotMode = !switchedPlayer && lastPotActive != potActive;
            boolean snapAfterTick = switchedPlayer || changedDimension || toggledPotMode || teleported || !state.isInitialized();

            state.setInputs(rotFwd, rotBack, extend, retract);
            HammerSimulation.tick(player, state);
            ClientPacketHandler.applyPendingLocalReconcile(player, state);
            if (snapAfterTick) {
                state.snapInterpolationToCurrent();
            }

            lastLocalPlayerId = player.getId();
            lastDimension = dimension;
            lastPotActive = potActive;
        }

        ClientPacketHandler.applyPendingRemoteSyncs(mc.level, player);
    }
}
