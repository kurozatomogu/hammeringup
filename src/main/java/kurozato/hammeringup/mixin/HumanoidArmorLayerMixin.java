package kurozato.hammeringup.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import kurozato.hammeringup.capability.HammerStateHelper;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses vanilla boots armor rendering when wearing hammeringup:pot_boots,
 * since the 3D Decorated Pot is already rendered cleanly by PotRenderLayer.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<T extends LivingEntity, M extends HumanoidModel<T>, A extends HumanoidModel<T>> {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void hammeringup$hidePotBootsArmorLayer(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            T entity,
            EquipmentSlot slot,
            int packedLight,
            A model,
            CallbackInfo ci
    ) {
        if (slot == EquipmentSlot.FEET && HammerStateHelper.isPotBoots(entity.getItemBySlot(EquipmentSlot.FEET))) {
            ci.cancel();
        }
    }
}
