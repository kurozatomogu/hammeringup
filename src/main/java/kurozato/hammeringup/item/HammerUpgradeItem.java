package kurozato.hammeringup.item;

import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerAdvancements;
import kurozato.hammeringup.data.HammerParticleHelper;
import kurozato.hammeringup.data.HammerSoundHelper;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class HammerUpgradeItem extends Item {
    private final HammerTier targetTier;

    public HammerUpgradeItem(HammerTier targetTier, Properties properties) {
        super(properties);
        this.targetTier = targetTier;
    }

    public HammerTier getTargetTier() {
        return targetTier;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return targetTier.hasFoil();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        HammerState state = HammerStateHelper.getStateOrNull(player);
        if (state == null) {
            return InteractionResultHolder.pass(stack);
        }

        if (state.getTier().getLevel() >= targetTier.getLevel()) {
            player.sendSystemMessage(Component.translatable(
                    "message.hammeringup.upgrade.already_reached",
                    Component.translatable(state.getTier().getTranslationKey()).withStyle(state.getTier().getColor())
            ).withStyle(ChatFormatting.YELLOW));
            return InteractionResultHolder.fail(stack);
        }

        state.setTier(targetTier);
        HammerStateHelper.syncHammerStackTier(player, targetTier);
        HammerAdvancements.grantTierProgress(player, targetTier);
        if (player instanceof ServerPlayer serverPlayer) {
            HammerStateHelper.syncToClient(serverPlayer, false);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        HammerSoundHelper.playTierUpgrade(player, targetTier);
        HammerParticleHelper.spawnTierUpgrade(player, targetTier);

        player.sendSystemMessage(Component.translatable(
                "message.hammeringup.upgrade.success",
                Component.translatable(targetTier.getTranslationKey()).withStyle(targetTier.getColor())
        ).withStyle(ChatFormatting.GREEN));

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(
                "tooltip.hammeringup.damage",
                String.format(Locale.ROOT, "%.1f", targetTier.getAttackDamage())
        ).withStyle(ChatFormatting.DARK_GREEN));

        tooltip.add(Component.translatable(
                "tooltip.hammeringup.pot_armor",
                String.format(Locale.ROOT, "%.1f", targetTier.getPotArmor())
        ).withStyle(ChatFormatting.BLUE));

        tooltip.add(Component.translatable(
                "tooltip.hammeringup.reach_speed",
                String.format(Locale.ROOT, "+%.1f", targetTier.getMaxLengthBonus()),
                String.format(Locale.ROOT, "%.2f", targetTier.getRotationSpeedMultiplier())
        ).withStyle(ChatFormatting.GRAY));

        switch (targetTier) {
            case DIAMOND -> tooltip.add(Component.translatable("tooltip.hammeringup.tier_perk.diamond").withStyle(ChatFormatting.GRAY));
            case NETHERITE -> tooltip.add(Component.translatable("tooltip.hammeringup.tier_perk.netherite").withStyle(ChatFormatting.GRAY));
            case ULTIMATE -> tooltip.add(Component.translatable("tooltip.hammeringup.tier_perk.ultimate").withStyle(ChatFormatting.GRAY));
            default -> {
            }
        }
    }
}
