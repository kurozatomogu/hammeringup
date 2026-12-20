package kurozato.hammeringup.capability;

import kurozato.hammeringup.Hammeringup;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class HammerCapabilityProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation ID = new ResourceLocation(Hammeringup.MODID, "hammer_state");
    public static final Capability<IHammerCapability> CAPABILITY =
            CapabilityManager.get(new CapabilityToken<>() {});

    private final HammerCapability backend = new HammerCapability();
    private LazyOptional<IHammerCapability> optional = LazyOptional.of(() -> backend);

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == CAPABILITY) {
            if (!optional.isPresent()) {
                optional = LazyOptional.of(() -> backend);
            }
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return backend.getState().saveNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        backend.getState().loadNBT(nbt);
    }

    public void invalidate() {
        optional.invalidate();
    }
}
