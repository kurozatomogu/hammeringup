package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum HammerTier {
    STONE(0, "stone", Items.STONE_PICKAXE, false, ChatFormatting.GRAY),
    IRON(1, "iron", Items.IRON_PICKAXE, false, ChatFormatting.WHITE),
    DIAMOND(2, "diamond", Items.DIAMOND_PICKAXE, false, ChatFormatting.AQUA),
    NETHERITE(3, "netherite", Items.NETHERITE_PICKAXE, false, ChatFormatting.DARK_PURPLE),
    ULTIMATE(4, "ultimate", Items.GOLDEN_PICKAXE, true, ChatFormatting.GOLD);

    private final int level;
    private final String id;
    private final Item pickaxeItem;
    private final boolean foil;
    private final ChatFormatting color;

    HammerTier(int level, String id, Item pickaxeItem, boolean foil, ChatFormatting color) {
        this.level = level;
        this.id = id;
        this.pickaxeItem = pickaxeItem;
        this.foil = foil;
        this.color = color;
    }

    public int getLevel() {
        return level;
    }

    public String getId() {
        return id;
    }

    public Item getPickaxeItem() {
        return pickaxeItem;
    }

    public boolean hasFoil() {
        return foil;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public String getTranslationKey() {
        return "tier.hammeringup." + id;
    }

    public boolean canWalkOnLava() {
        return this.level >= NETHERITE.level;
    }

    public boolean canVoidHook() {
        return this.level >= ULTIMATE.level;
    }

    public float getAttackDamage() {
        return switch (this) {
            case STONE -> HammeringupConfig.TIER_STONE_DAMAGE.get().floatValue();
            case IRON -> HammeringupConfig.TIER_IRON_DAMAGE.get().floatValue();
            case DIAMOND -> HammeringupConfig.TIER_DIAMOND_DAMAGE.get().floatValue();
            case NETHERITE -> HammeringupConfig.TIER_NETHERITE_DAMAGE.get().floatValue();
            case ULTIMATE -> HammeringupConfig.TIER_ULTIMATE_DAMAGE.get().floatValue();
        };
    }

    public double getPotArmor() {
        return switch (this) {
            case STONE -> HammeringupConfig.TIER_STONE_ARMOR.get();
            case IRON -> HammeringupConfig.TIER_IRON_ARMOR.get();
            case DIAMOND -> HammeringupConfig.TIER_DIAMOND_ARMOR.get();
            case NETHERITE -> HammeringupConfig.TIER_NETHERITE_ARMOR.get();
            case ULTIMATE -> HammeringupConfig.TIER_ULTIMATE_ARMOR.get();
        };
    }

    public float getMaxLengthBonus() {
        return switch (this) {
            case STONE -> 0.0F;
            case IRON -> HammeringupConfig.TIER_IRON_MAX_LENGTH_BONUS.get().floatValue();
            case DIAMOND, NETHERITE -> HammeringupConfig.TIER_DIAMOND_MAX_LENGTH_BONUS.get().floatValue();
            case ULTIMATE -> HammeringupConfig.TIER_ULTIMATE_MAX_LENGTH_BONUS.get().floatValue();
        };
    }

    public float getRotationSpeedMultiplier() {
        return switch (this) {
            case STONE -> 1.0F;
            case IRON -> HammeringupConfig.TIER_IRON_ROTATION_MULTIPLIER.get().floatValue();
            case DIAMOND, NETHERITE -> HammeringupConfig.TIER_DIAMOND_ROTATION_MULTIPLIER.get().floatValue();
            case ULTIMATE -> HammeringupConfig.TIER_ULTIMATE_ROTATION_MULTIPLIER.get().floatValue();
        };
    }

    public double getItemHookRadiusBonus() {
        return this.level >= IRON.level ? HammeringupConfig.TIER_IRON_ITEM_HOOK_BONUS.get() : 0.0;
    }

    public double getTipGripBonus() {
        return this.level >= DIAMOND.level ? HammeringupConfig.TIER_DIAMOND_GRIP_BONUS.get() : 0.0;
    }

    public float getWaterRotationBonus() {
        return this.level >= DIAMOND.level
                ? HammeringupConfig.TIER_DIAMOND_WATER_RESIST_REDUCTION.get().floatValue()
                : 0.0F;
    }

    public float getRotationBoostBonus() {
        return this.level >= DIAMOND.level
                ? HammeringupConfig.TIER_DIAMOND_ROTATION_BOOST_BONUS.get().floatValue()
                : 0.0F;
    }

    public float getPogoForceMultiplier() {
        return this.level >= NETHERITE.level
                ? HammeringupConfig.TIER_NETHERITE_POGO_MULTIPLIER.get().floatValue()
                : 1.0F;
    }

    public static HammerTier fromLevel(int level) {
        HammerTier[] values = values();
        if (level <= 0) {
            return STONE;
        }
        if (level >= values.length) {
            return ULTIMATE;
        }
        return values[level];
    }

    @Nullable
    public static HammerTier byName(String name) {
        if (name == null) {
            return null;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        for (HammerTier tier : values()) {
            if (tier.id.equals(lower)) {
                return tier;
            }
        }
        return null;
    }
}
