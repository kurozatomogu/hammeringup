package kurozato.hammeringup.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.config.HammeringupConfig;
import kurozato.hammeringup.data.HammerMath;
import kurozato.hammeringup.data.HammerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = Hammeringup.MODID, value = Dist.CLIENT)
public final class HammerDebugRenderer {
    private static final double TIP_BOX_HALF_SIZE = 0.11;
    private static final double ANCHOR_OUTER_HALF_SIZE = 0.16;
    private static final double ANCHOR_INNER_HALF_SIZE = 0.07;

    private HammerDebugRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!HammeringupConfig.DEBUG_RENDER_ENABLED.get()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state == null || !HammerStateHelper.isPotModeActive(player, state)) {
            return;
        }

        float partialTick = event.getPartialTick();
        Vec3 camPos = event.getCamera().getPosition();
        Vec3 pivotWorld = HammerMath.getShoulderPivot(player, partialTick);
        Vec3 pivot = pivotWorld.subtract(camPos);

        boolean grounded = state.isGrounded() && state.getAnchorPos() != null;
        Vec3 tip;
        if (grounded) {
            tip = state.getAnchorPos().subtract(camPos);
        } else {
            float yaw = HammerMath.lerpAngle(partialTick, state.getPrevPlaneYaw(), state.getPlaneYaw());
            float angle = HammerMath.lerpAngle(partialTick, state.getPrevArmAngle(), state.getArmAngle());
            float length = Mth.lerp(partialTick, state.getPrevEffectiveLength(), state.getEffectiveLength());
            tip = HammerMath.getHammerTip(player, yaw, angle, length, partialTick).subtract(camPos);
        }

        Vec3 delta = tip.subtract(pivot);
        Vec3 normal = delta.lengthSqr() > 1.0e-6 ? delta.normalize() : new Vec3(0.0, 1.0, 0.0);

        // Color coding: grounded = red/orange, ungrounded = cyan/white (yellow tint when extending)
        float lineR;
        float lineG;
        float lineB;
        if (grounded) {
            lineR = 1.00F;
            lineG = 0.30F;
            lineB = 0.10F;
        } else if (state.isExtending()) {
            lineR = 0.90F;
            lineG = 1.00F;
            lineB = 1.00F;
        } else if (state.isRetractBoostActive()) {
            lineR = 0.60F;
            lineG = 0.95F;
            lineB = 1.00F;
        } else {
            lineR = 0.20F;
            lineG = 0.90F;
            lineB = 1.00F;
        }

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer lineConsumer = bufferSource.getBuffer(RenderType.lines());

        poseStack.pushPose();
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f normMat = pose.normal();

        // Draw shaft line from shoulder pivot to tip/anchor
        lineConsumer.vertex(mat, (float) pivot.x, (float) pivot.y, (float) pivot.z)
                .color(lineR, lineG, lineB, 1.0F)
                .normal(normMat, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();
        lineConsumer.vertex(mat, (float) tip.x, (float) tip.y, (float) tip.z)
                .color(lineR, lineG, lineB, 1.0F)
                .normal(normMat, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();

        if (grounded) {
            // Prominent dual-box anchor marker at anchorPos
            AABB outerBox = new AABB(
                    tip.x - ANCHOR_OUTER_HALF_SIZE, tip.y - ANCHOR_OUTER_HALF_SIZE, tip.z - ANCHOR_OUTER_HALF_SIZE,
                    tip.x + ANCHOR_OUTER_HALF_SIZE, tip.y + ANCHOR_OUTER_HALF_SIZE, tip.z + ANCHOR_OUTER_HALF_SIZE
            );
            AABB innerBox = new AABB(
                    tip.x - ANCHOR_INNER_HALF_SIZE, tip.y - ANCHOR_INNER_HALF_SIZE, tip.z - ANCHOR_INNER_HALF_SIZE,
                    tip.x + ANCHOR_INNER_HALF_SIZE, tip.y + ANCHOR_INNER_HALF_SIZE, tip.z + ANCHOR_INNER_HALF_SIZE
            );
            LevelRenderer.renderLineBox(poseStack, lineConsumer, outerBox, 1.00F, 0.20F, 0.08F, 1.0F);
            LevelRenderer.renderLineBox(poseStack, lineConsumer, innerBox, 1.00F, 0.90F, 0.15F, 1.0F);
        } else {
            // Airborne tip marker in crisp white/cyan
            AABB tipBox = new AABB(
                    tip.x - TIP_BOX_HALF_SIZE, tip.y - TIP_BOX_HALF_SIZE, tip.z - TIP_BOX_HALF_SIZE,
                    tip.x + TIP_BOX_HALF_SIZE, tip.y + TIP_BOX_HALF_SIZE, tip.z + TIP_BOX_HALF_SIZE
            );
            LevelRenderer.renderLineBox(poseStack, lineConsumer, tipBox, 0.90F, 0.98F, 1.00F, 1.0F);
        }

        poseStack.popPose();
        bufferSource.endBatch(RenderType.lines());
    }
}
