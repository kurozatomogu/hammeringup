package kurozato.hammeringup.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class PotBootsItem extends ArmorItem {
    private static final UUID POT_ARMOR_MODIFIER_UUID = UUID.fromString("e4a1f620-3b19-4c88-9a14-7b2e0c551001");

    public PotBootsItem(Properties properties) {
        super(PotArmorMaterial.INSTANCE, Type.BOOTS, properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot == EquipmentSlot.FEET) {
            HammerTier tier = HammerItem.getTier(stack);
            double armor = tier.getPotArmor();
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
            if (armor > 0.0) {
                builder.put(
                        Attributes.ARMOR,
                        new AttributeModifier(POT_ARMOR_MODIFIER_UUID, "Pot boots armor", armor, AttributeModifier.Operation.ADDITION)
                );
            }
            return builder.build();
        }
        return ImmutableMultimap.of();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return HammerItem.getTier(stack).hasFoil();
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        // Unbreakable
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        HammerTier tier = HammerItem.getTier(stack);
        tooltip.add(Component.translatable(
                "tooltip.hammeringup.tier",
                Component.translatable(tier.getTranslationKey()).withStyle(tier.getColor())
        ).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.hammeringup.pot_armor",
                String.format(Locale.ROOT, "%.1f", tier.getPotArmor())
        ).withStyle(ChatFormatting.BLUE));
    }

    private enum PotArmorMaterial implements ArmorMaterial {
        INSTANCE;

        @Override
        public int getDurabilityForType(Type type) {
            return 0;
        }

        @Override
        public int getDefenseForType(Type type) {
            return 0;
        }

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.DECORATED_POT_PLACE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return "hammeringup:pot";
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }
}
