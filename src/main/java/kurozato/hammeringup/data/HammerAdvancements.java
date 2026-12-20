package kurozato.hammeringup.data;

import kurozato.hammeringup.Hammeringup;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Server-side helper for granting custom Hammering Up advancements.
 * Uses minecraft:impossible criteria for reliable triggering and straightforward porting.
 */
public final class HammerAdvancements {
    public static final String ROOT = "root";
    public static final String CLIMB_BY_HAND = "climb_by_hand";
    public static final String HOOK_ITEM = "hook_item";
    public static final String BOAT_PADDLE = "boat_paddle";
    public static final String BOAT_CRASH = "boat_crash";
    public static final String HEAVY_MOUNT = "heavy_mount";
    public static final String MINECART_RIDE = "minecart_ride";
    public static final String TIER_IRON = "tier_iron";
    public static final String TIER_DIAMOND = "tier_diamond";
    public static final String TIER_NETHERITE = "tier_netherite";
    public static final String LAVA_WALKER = "lava_walker";
    public static final String VOID_HOOK = "void_hook";
    public static final String BOTTOMLESS_POT = "bottomless_pot";
    public static final String BIG_FALL = "big_fall";
    public static final String HIGH_ALTITUDE = "high_altitude";
    public static final String POT_NEMESIS = "pot_nemesis";
    public static final String SORRY_VILLAGER = "sorry_villager";
    public static final String CANNIBALISM = "cannibalism";

    private HammerAdvancements() {
    }

    public static void grant(Player player, String id) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Advancement advancement = serverPlayer.server.getAdvancements()
                .getAdvancement(new ResourceLocation(Hammeringup.MODID, id));
        if (advancement == null) {
            return;
        }
        AdvancementProgress progress = serverPlayer.getAdvancements().getOrStartProgress(advancement);
        if (progress.isDone()) {
            return;
        }
        for (String criterion : progress.getRemainingCriteria()) {
            serverPlayer.getAdvancements().award(advancement, criterion);
        }
    }

    /**
     * Grants all tier advancements up to and including the given tier (supports tier skipping).
     */
    public static void grantTierProgress(Player player, HammerTier tier) {
        if (tier.getLevel() >= HammerTier.IRON.getLevel()) {
            grant(player, TIER_IRON);
        }
        if (tier.getLevel() >= HammerTier.DIAMOND.getLevel()) {
            grant(player, TIER_DIAMOND);
        }
        if (tier.getLevel() >= HammerTier.NETHERITE.getLevel()) {
            grant(player, TIER_NETHERITE);
        }
    }
}
