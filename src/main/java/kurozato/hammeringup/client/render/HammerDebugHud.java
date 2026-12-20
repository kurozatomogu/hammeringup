package kurozato.hammeringup.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.config.HammeringupConfig;
import kurozato.hammeringup.data.HammerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = Hammeringup.MODID, value = Dist.CLIENT)
public final class HammerDebugHud {
    private static final float DEBUG_HUD_SCALE = 0.75F;

    private HammerDebugHud() {
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id())) {
            return;
        }

        boolean showMinimal = HammeringupConfig.MINIMAL_HUD_ENABLED.get();
        boolean showDebug = HammeringupConfig.DEBUG_HUD_ENABLED.get();
        if (!showMinimal && !showDebug) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }

        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state == null
                || !HammerStateHelper.isPotModeActive(player, state)
                || !HammerStateHelper.isHoldingHammer(player)) {
            return;
        }

        GuiGraphics guiGraphics = event.getGuiGraphics();
        int centerX = event.getWindow().getGuiScaledWidth() / 2;
        int centerY = event.getWindow().getGuiScaledHeight() / 2;

        if (showMinimal) {
            renderMinimalIndicator(guiGraphics, state, centerX, centerY + 10);
        }

        if (showDebug) {
            renderDetailedDebugHud(guiGraphics, mc.font, player, state, centerX, centerY + (showMinimal ? 20 : 12));
        }
    }

    /**
     * Renders a subtle, Minecraft-style miniature indicator below the crosshair:
     * - Ungrounded: translucent light-gray/cyan hollow pip
     * - Grounded (block): warm orange-red solid pip
     * - Grounded (water): bright aqua solid pip
     * - Boost / High momentum: glowing gold side accents
     */
    private static void renderMinimalIndicator(GuiGraphics guiGraphics, HammerState state, int cx, int y) {
        boolean grounded = state.isGrounded();
        boolean waterAnchor = grounded && state.isAnchorWater();
        float baseSpeed = HammeringupConfig.BASE_ANGULAR_SPEED.get().floatValue();
        boolean highMomentum = state.isRetractBoostActive()
                || (baseSpeed > 0.01F && state.getRecentPeakAngularSpeed() >= baseSpeed * 0.95F);

        int halfW = state.isExtending() ? 7 : 5;
        int h = 3;

        // Subtle dark border
        guiGraphics.fill(cx - halfW - 1, y - 1, cx + halfW + 1, y + h + 1, 0x88000000);

        int fillColor;
        if (grounded) {
            fillColor = waterAnchor ? 0xEE29B6F6 : 0xEEFF5722;
        } else if (highMomentum) {
            fillColor = 0xEEFFD54F;
        } else if (state.isExtending()) {
            fillColor = 0xCCFFFFFF;
        } else {
            fillColor = 0x77B0BEC5;
        }

        guiGraphics.fill(cx - halfW, y, cx + halfW, y + h, fillColor);

        // Bright gold flank pips when rotational boost / high momentum is active
        if (highMomentum) {
            guiGraphics.fill(cx - halfW - 3, y, cx - halfW - 2, y + h, 0xFFFFD54F);
            guiGraphics.fill(cx + halfW + 2, y, cx + halfW + 3, y + h, 0xFFFFD54F);
        }
    }

    private static void renderDetailedDebugHud(
            GuiGraphics guiGraphics,
            Font font,
            Player player,
            HammerState state,
            int centerX,
            int startY
    ) {
        String statusTag = "";
        if (state.isExtending()) {
            statusTag = " [EXT]";
        } else if (state.isRetracting()) {
            statusTag = " [RET]";
        } else if (state.isRetractBoostActive()) {
            statusTag = " [BOOST]";
        }

        boolean grounded = state.isGrounded();
        boolean inWater = player.isInWater() && !player.isPassenger();
        Vec3 vel = player.getDeltaMovement();
        double speed = vel.length();

        String line1 = String.format(
                Locale.ROOT,
                "Angle: %5.1f° | Len: %.2f%s",
                state.getArmAngle(),
                state.getCurrentLength(),
                statusTag
        );
        String line2 = String.format(
                Locale.ROOT,
                "Vel: %+5.1f°/t | Yaw: %6.1f°",
                state.getAngularVelocity(),
                state.getPlaneYaw()
        );
        String line3 = String.format(
                Locale.ROOT,
                "Grounded: %s | Water: %s | Spd: %.2f (Y:%+.2f)",
                grounded ? (state.isAnchorWater() ? "WATER" : "YES") : "NO",
                inWater ? "YES" : "NO",
                speed,
                vel.y
        );

        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(centerX, startY, 0.0F);
        poseStack.scale(DEBUG_HUD_SCALE, DEBUG_HUD_SCALE, 1.0F);

        int w1 = font.width(line1);
        int w2 = font.width(line2);
        int w3 = font.width(line3);

        int color1 = grounded ? 0xFF7043 : (state.isExtending() ? 0xFFE066 : 0xE0F7FA);
        int color2 = 0xCFD8DC;
        int color3 = grounded ? 0xFF8A65 : (inWater ? 0x4FC3F7 : 0xB0BEC5);

        int lineStep = font.lineHeight + 2;
        guiGraphics.drawString(font, line1, -w1 / 2, 0, color1, true);
        guiGraphics.drawString(font, line2, -w2 / 2, lineStep, color2, true);
        guiGraphics.drawString(font, line3, -w3 / 2, lineStep * 2, color3, true);

        poseStack.popPose();
    }
}
