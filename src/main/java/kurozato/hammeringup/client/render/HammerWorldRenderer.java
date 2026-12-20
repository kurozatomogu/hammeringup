package kurozato.hammeringup.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerMath;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Hammeringup.MODID, value = Dist.CLIENT)
public final class HammerWorldRenderer {
    private static final ResourceLocation SHAFT_TEXTURE =
            new ResourceLocation("minecraft", "textures/block/dark_oak_planks.png");
    private static final Map<HammerTier, ItemStack> TIER_HEAD_STACKS = new EnumMap<>(HammerTier.class);
    private static final float SHAFT_HALF_WIDTH = 0.042F;
    private static final float HEAD_SCALE = 0.95F;

    static {
        for (HammerTier tier : HammerTier.values()) {
            ItemStack stack = new ItemStack(tier.getPickaxeItem());
            if (tier.hasFoil()) {
                stack.enchant(Enchantments.UNBREAKING, 1);
            }
            TIER_HEAD_STACKS.put(tier, stack);
        }
    }

    private HammerWorldRenderer() {
    }

    /**
     * Hides the vanilla first-person main-hand item while holding the hammer in pot mode
     * so it does not double-render over the 3D world hammer.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null
                && HammerStateHelper.isPotModeActive(player)
                && HammerStateHelper.isHoldingHammer(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        float partialTick = event.getPartialTick();
        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        boolean renderedAny = false;
        for (Player player : mc.level.players()) {
            HammerState state = HammerStateHelper.getStateOrNull(player);
            if (state == null
                    || !HammerStateHelper.isPotModeActive(player, state)
                    || !HammerStateHelper.isHoldingHammer(player)) {
                continue;
            }

            boolean isFirstPersonSelf = player == mc.player && mc.options.getCameraType().isFirstPerson();
            renderHammerForPlayer(mc, player, state, partialTick, camPos, poseStack, bufferSource, isFirstPersonSelf);
            renderedAny = true;
        }

        if (renderedAny) {
            bufferSource.endBatch();
        }
    }

    private static void renderHammerForPlayer(
            Minecraft mc,
            Player player,
            HammerState state,
            float partialTick,
            Vec3 camPos,
            PoseStack poseStack,
            MultiBufferSource.BufferSource bufferSource,
            boolean isFirstPersonSelf
    ) {
        float renderYaw = Mth.rotLerp(partialTick, state.getPrevPlaneYaw(), state.getPlaneYaw());
        float renderAngle = Mth.rotLerp(partialTick, state.getPrevArmAngle(), state.getArmAngle());
        float renderLength = Mth.lerp(partialTick, state.getPrevEffectiveLength(), state.getEffectiveLength());

        Vec3 playerPos = player.getPosition(partialTick);
        Vec3 pivotWorld = playerPos.add(0.0, player.getEyeHeight() - 0.22, 0.0);
        // Slightly offset pivot toward right shoulder so first-person view stays clean
        double yawRad = Math.toRadians(renderYaw);
        Vec3 rightVec = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        Vec3 visualPivotWorld = pivotWorld.add(rightVec.scale(isFirstPersonSelf ? 0.22 : 0.28))
                .add(0.0, isFirstPersonSelf ? -0.10 : 0.0, 0.0);

        Vec3 tipWorld;
        if (state.isGrounded() && state.getAnchorPos() != null) {
            tipWorld = state.getAnchorPos();
        } else {
            tipWorld = pivotWorld.add(HammerMath.getHammerDirection(renderYaw, renderAngle).scale(renderLength));
        }

        Vec3 delta = tipWorld.subtract(visualPivotWorld);
        double dist = delta.length();
        if (dist < 0.05) {
            return;
        }
        Vec3 dir = delta.scale(1.0 / dist);

        // Build a consistent right-handed orthonormal basis shared by shaft and pickaxe head
        // so both rotate smoothly without singularity near straight down or angle mismatch.
        Vec3 rawSide = rightVec.subtract(dir.scale(rightVec.dot(dir)));
        Vec3 side;
        if (rawSide.lengthSqr() > 1.0e-6) {
            side = rawSide.normalize();
        } else {
            Vec3 fallback = Math.abs(dir.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            side = fallback.cross(dir).normalize();
        }
        Vec3 headPerp = side.cross(dir);

        Vec3 midWorld = visualPivotWorld.lerp(tipWorld, 0.5);
        int packedLight = LevelRenderer.getLightColor(mc.level, BlockPos.containing(midWorld));
        int tipLight = LevelRenderer.getLightColor(mc.level, BlockPos.containing(tipWorld));

        Vec3 pivotRel = visualPivotWorld.subtract(camPos);
        Vec3 tipRel = tipWorld.subtract(camPos);

        // 1. Render telescoping wooden shaft from shoulder pivot to just before the pickaxe head
        float shaftLen = (float) Math.max(0.05, dist - 0.28);
        poseStack.pushPose();
        poseStack.translate(pivotRel.x, pivotRel.y, pivotRel.z);
        // Local +Y = dir, +Z = side, +X = -headPerp (right-handed: (-headPerp) x dir = side)
        Matrix3f shaftBasis = new Matrix3f(
                (float) -headPerp.x, (float) -headPerp.y, (float) -headPerp.z,
                (float) dir.x, (float) dir.y, (float) dir.z,
                (float) side.x, (float) side.y, (float) side.z
        );
        Quaternionf shaftRot = new Quaternionf().setFromNormalized(shaftBasis);
        poseStack.mulPose(shaftRot);

        VertexConsumer shaftConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SHAFT_TEXTURE));
        renderShaftBox(poseStack, shaftConsumer, SHAFT_HALF_WIDTH, shaftLen, packedLight);
        poseStack.popPose();

        // 2. Render pickaxe head at the tip aligned to the exact same interpolated basis as the shaft
        Vec3 headPosRel = tipRel.subtract(dir.scale(0.18));
        poseStack.pushPose();
        poseStack.translate(headPosRel.x, headPosRel.y, headPosRel.z);
        // Local +X = dir, +Y = headPerp, +Z = side (right-handed: dir x headPerp = side)
        Matrix3f headBasis = new Matrix3f(
                (float) dir.x, (float) dir.y, (float) dir.z,
                (float) headPerp.x, (float) headPerp.y, (float) headPerp.z,
                (float) side.x, (float) side.y, (float) side.z
        );
        Quaternionf headRot = new Quaternionf().setFromNormalized(headBasis);
        poseStack.mulPose(headRot);
        // Vanilla pickaxe sprite points diagonally (+45 deg); align handle along shaft (+X) and head at tip
        poseStack.mulPose(Axis.ZP.rotationDegrees(-45.0F));
        poseStack.scale(HEAD_SCALE, HEAD_SCALE, HEAD_SCALE);

        ItemStack headStack = TIER_HEAD_STACKS.getOrDefault(state.getTier(), new ItemStack(Items.STONE_PICKAXE));
        mc.getItemRenderer().renderStatic(
                headStack,
                ItemDisplayContext.NONE,
                tipLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                mc.level,
                player.getId()
        );
        poseStack.popPose();
    }

    private static void renderShaftBox(
            PoseStack poseStack,
            VertexConsumer consumer,
            float w,
            float len,
            int packedLight
    ) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f norm = pose.normal();

        float vMax = Math.max(1.0F, len * 2.0F);
        float u0 = 0.25F;
        float u1 = 0.45F;

        // +Z face
        quad(consumer, mat, norm, -w, 0, w, w, 0, w, w, len, w, -w, len, w, u0, 0, u1, vMax, 0, 0, 1, packedLight);
        // -Z face
        quad(consumer, mat, norm, w, 0, -w, -w, 0, -w, -w, len, -w, w, len, -w, u0, 0, u1, vMax, 0, 0, -1, packedLight);
        // +X face
        quad(consumer, mat, norm, w, 0, w, w, 0, -w, w, len, -w, w, len, w, u0, 0, u1, vMax, 1, 0, 0, packedLight);
        // -X face
        quad(consumer, mat, norm, -w, 0, -w, -w, 0, w, -w, len, w, -w, len, -w, u0, 0, u1, vMax, -1, 0, 0, packedLight);
        // Top cap (+Y)
        quad(consumer, mat, norm, -w, len, w, w, len, w, w, len, -w, -w, len, -w, u0, 0, u1, 0.2F, 0, 1, 0, packedLight);
        // Bottom cap (-Y)
        quad(consumer, mat, norm, -w, 0, -w, w, 0, -w, w, 0, w, -w, 0, w, u0, 0, u1, 0.2F, 0, -1, 0, packedLight);
    }

    private static void quad(
            VertexConsumer consumer,
            Matrix4f mat,
            Matrix3f norm,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float u0, float v0, float u1, float v1,
            float nx, float ny, float nz,
            int light
    ) {
        consumer.vertex(mat, x0, y0, z0).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
        consumer.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
        consumer.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
        consumer.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
    }
}
