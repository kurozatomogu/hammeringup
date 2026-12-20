package kurozato.hammeringup;

import kurozato.hammeringup.capability.HammerCapabilityHandler;
import kurozato.hammeringup.command.HammeringupCommand;
import kurozato.hammeringup.config.HammeringupConfig;
import kurozato.hammeringup.event.HammerGameplayEvents;
import kurozato.hammeringup.event.MountWeightPenaltyHandler;
import kurozato.hammeringup.item.ModItems;
import kurozato.hammeringup.network.NetworkHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Hammeringup.MODID)
public class Hammeringup {
    public static final String MODID = "hammeringup";

    public Hammeringup() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(HammerCapabilityHandler::onRegisterCapabilities);
        modEventBus.addListener(ModItems::addCreativeTabContents);

        MinecraftForge.EVENT_BUS.register(HammerCapabilityHandler.class);
        MinecraftForge.EVENT_BUS.register(HammerGameplayEvents.class);
        MinecraftForge.EVENT_BUS.register(MountWeightPenaltyHandler.class);
        MinecraftForge.EVENT_BUS.register(HammeringupCommand.class);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HammeringupConfig.COMMON_SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
    }
}
