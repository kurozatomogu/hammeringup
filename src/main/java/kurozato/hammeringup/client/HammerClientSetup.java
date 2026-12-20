package kurozato.hammeringup.client;

import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.item.HammerItem;
import kurozato.hammeringup.item.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Hammeringup.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HammerClientSetup {
    private HammerClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
                ModItems.HAMMER.get(),
                new ResourceLocation(Hammeringup.MODID, "tier"),
                (stack, level, entity, seed) -> {
                    int stackTier = HammerItem.getTier(stack).getLevel();
                    if (entity instanceof net.minecraft.world.entity.player.Player player) {
                        int capTier = kurozato.hammeringup.capability.HammerStateHelper.getTier(player).getLevel();
                        return (float) Math.max(stackTier, capTier);
                    }
                    return (float) stackTier;
                }
        ));
    }
}
