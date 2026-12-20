package kurozato.hammeringup.item;

import kurozato.hammeringup.data.HammerTier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class HammerItem extends Item {
    public static final String TAG_TIER = "HammerTier";

    public HammerItem(Properties properties) {
        super(properties);
    }

    public static HammerTier getTier(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_TIER)) {
            return HammerTier.fromLevel(tag.getInt(TAG_TIER));
        }
        return HammerTier.STONE;
    }

    public static void setTier(ItemStack stack, HammerTier tier) {
        stack.getOrCreateTag().putInt(TAG_TIER, tier.getLevel());
    }

    @Override
    public Component getName(ItemStack stack) {
        HammerTier tier = getTier(stack);
        return Component.translatable(
                "item.hammeringup.hammer.tiered",
                Component.translatable(tier.getTranslationKey())
        ).withStyle(tier.getColor());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getTier(stack).hasFoil();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        HammerTier tier = getTier(stack);
        tooltip.add(Component.translatable(
                "tooltip.hammeringup.tier",
                Component.translatable(tier.getTranslationKey()).withStyle(tier.getColor())
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.hammeringup.damage",
                String.format(Locale.ROOT, "%.1f", tier.getAttackDamage())
        ).withStyle(ChatFormatting.DARK_GREEN));

        if (tier.getLevel() > 0) {
            tooltip.add(Component.translatable(
                    "tooltip.hammeringup.reach_speed",
                    String.format(Locale.ROOT, "+%.1f", tier.getMaxLengthBonus()),
                    String.format(Locale.ROOT, "%.2f", tier.getRotationSpeedMultiplier())
            ).withStyle(ChatFormatting.GRAY));
        }
        switch (tier) {
            case DIAMOND -> tooltip.add(Component.translatable("tooltip.hammeringup.tier_perk.diamond").withStyle(ChatFormatting.GRAY));
            case NETHERITE -> tooltip.add(Component.translatable("tooltip.hammeringup.tier_perk.netherite").withStyle(ChatFormatting.GRAY));
            case ULTIMATE -> tooltip.add(Component.translatable("tooltip.hammeringup.tier_perk.ultimate").withStyle(ChatFormatting.GRAY));
            default -> {
            }
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }
}
