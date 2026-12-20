package kurozato.hammeringup.capability;

import kurozato.hammeringup.data.HammerState;

public class HammerCapability implements IHammerCapability {
    private final HammerState state = new HammerState();

    @Override
    public HammerState getState() {
        return state;
    }
}
