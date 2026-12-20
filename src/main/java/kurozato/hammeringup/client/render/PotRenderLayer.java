package kurozato.hammeringup.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders a vanilla Minecraft 1.20.1 Decorated Pot covering the player's lower body
 * while pot mode is active. At Tier 4 (Ultimate), upgrades to an enchanted Golden Pot
 * rendered using vanilla gold_block texture + enchantment glint (no extra PNGs needed).
 */
public class PotRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ItemStack DECORATED_POT_STACK = new ItemStack(Items.DECORATED_POT);
    private static final ResourceLocation GOLD_BLOCK_TEXTURE =
            new ResourceLocation("minecraft", "textures/block/gold_block.png");

    public PotRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (player.isInvisible() || !HammerStateHelper.isPotModeActive(player)) {
            return;
        }

        boolean isUltimate = HammerStateHelper.getTier(player) == HammerTier.ULTIMATE;

        poseStack.pushPose();
        // Follow the torso transform (handles body yaw, sneaking, boat/horse sitting)
        this.getParentModel().body.translateAndRotate(poseStack);
        // Position pot between waist (y=0.75) and feet (y=1.50) in Y-down model space
        poseStack.translate(0.0, 1.08, 0.0);
        // Flip to Y-up item space so the pot stands upright with the rim at the waist
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.scale(0.96F, 0.94F, 0.96F);

        if (isUltimate) {
            renderGoldenPot(poseStack, bufferSource, packedLight);
        } else {
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    DECORATED_POT_STACK,
                    ItemDisplayContext.NONE,
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    player.level(),
                    player.getId()
            );
        }
        poseStack.popPose();
    }

    /**
     * Renders a Decorated-Pot-proportioned Golden Pot (body + neck + rim)
     * with vanilla gold_block texture and enchantment glint.
     */
    private static void renderGoldenPot(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                bufferSource,
                RenderType.entityCutoutNoCull(GOLD_BLOCK_TEXTURE),
                false,
                true
        );

        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f norm = pose.normal();

        // Main body: 14x16x14 px -> half-width 0.4375, y = [-0.50, +0.34]
        drawBox(consumer, mat, norm, -0.4375F, -0.50F, -0.4375F, 0.4375F, 0.34F, 0.4375F, packedLight);
        // Neck: 8x3x8 px -> half-width 0.25, y = [+0.34, +0.44]
        drawBox(consumer, mat, norm, -0.25F, 0.34F, -0.25F, 0.25F, 0.44F, 0.25F, packedLight);
        // Rim / lip: 10x3x10 px -> half-width 0.3125, y = [+0.44, +0.56]
        drawBox(consumer, mat, norm, -0.3125F, 0.44F, -0.3125F, 0.3125F, 0.56F, 0.3125F, packedLight);
    }

    private static void drawBox(
            VertexConsumer c,
            Matrix4f mat,
            Matrix3f norm,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int light
    ) {
        // +Z (South)
        quad(c, mat, norm, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, light);
        // -Z (North)
        quad(c, mat, norm, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, light);
        // +X (East)
        quad(c, mat, norm, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, light);
        // -X (West)
        quad(c, mat, norm, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, light);
        // +Y (Top)
        quad(c, mat, norm, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, light);
        // -Y (Bottom)
        quad(c, mat, norm, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, light);
    }

    private static void quad(
            VertexConsumer c,
            Matrix4f mat,
            Matrix3f norm,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int light
    ) {
        c.vertex(mat, x0, y0, z0).color(255, 255, 255, 255).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
        c.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
        c.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
        c.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, nx, ny, nz).endVertex();
    }
}
