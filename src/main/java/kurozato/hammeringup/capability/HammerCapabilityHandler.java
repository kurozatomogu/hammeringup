package kurozato.hammeringup.capability;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HammerCapabilityHandler {
    private HammerCapabilityHandler() {
    }

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IHammerCapability.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            HammerCapabilityProvider provider = new HammerCapabilityProvider();
            event.addCapability(HammerCapabilityProvider.ID, provider);
            // Do NOT permanently invalidate the provider on Entity.invalidateCaps(), because
            // Forge fires invalidateCaps() + reviveCaps() during Nether/dimension transfers.
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player clone = event.getEntity();
        original.reviveCaps();
        try {
            original.getCapability(HammerCapabilityProvider.CAPABILITY).ifPresent(oldCap ->
                    clone.getCapability(HammerCapabilityProvider.CAPABILITY).ifPresent(newCap ->
                            newCap.getState().copyFrom(oldCap.getState())));
        } finally {
            original.invalidateCaps();
        }
    }
}
