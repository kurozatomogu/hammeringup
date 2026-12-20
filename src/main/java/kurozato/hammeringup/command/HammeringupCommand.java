package kurozato.hammeringup.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import kurozato.hammeringup.capability.HammerStateHelper;
import kurozato.hammeringup.data.HammerAdvancements;
import kurozato.hammeringup.data.HammerItemPickup;
import kurozato.hammeringup.data.HammerState;
import kurozato.hammeringup.data.HammerTier;
import kurozato.hammeringup.event.MountWeightPenaltyHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Arrays;

public final class HammeringupCommand {
    private HammeringupCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("hammeringup")
                        .then(Commands.literal("toggle")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    HammerState state = HammerStateHelper.getStateOrNull(player);
                                    if (state == null) {
                                        return 0;
                                    }
                                    boolean next = !state.isPotModeEnabled();
                                    state.setPotModeEnabled(next);
                                    if (next && !player.isCreative() && !player.isSpectator()) {
                                        HammerStateHelper.ensurePotEquipment(player);
                                    } else {
                                        HammerItemPickup.releaseAll(player.level(), player, state);
                                        state.clearInputs();
                                        state.setExtending(false);
                                        state.setRetracting(false);
                                        state.setAngularVelocity(0.0F);
                                        state.setRetractBoostTicks(0);
                                        state.resetMomentumState();
                                        state.clearAnchor();
                                        state.setEffectiveLength(state.getCurrentLength());
                                        state.setPrevTipPos(null);
                                        if (player.getVehicle() instanceof LivingEntity mount
                                                && !MountWeightPenaltyHandler.hasPotModePassenger(mount, player)) {
                                            MountWeightPenaltyHandler.removeWeightPenalty(mount);
                                        }
                                    }
                                    HammerStateHelper.syncToClient(player, true);
                                    ctx.getSource().sendSuccess(
                                            () -> Component.translatable(
                                                    next ? "command.hammeringup.toggle.on" : "command.hammeringup.toggle.off"
                                            ),
                                            false
                                    );
                                    return 1;
                                })
                        )
                        .then(Commands.literal("tier")
                                .then(Commands.argument("tier", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(HammerTier.values()).map(HammerTier::getId),
                                                builder
                                        ))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            String tierName = StringArgumentType.getString(ctx, "tier");
                                            HammerTier target = HammerTier.byName(tierName);
                                            if (target == null) {
                                                ctx.getSource().sendFailure(
                                                        Component.translatable("command.hammeringup.tier.invalid", tierName)
                                                );
                                                return 0;
                                            }
                                            HammerState state = HammerStateHelper.getStateOrNull(player);
                                            if (state == null) {
                                                return 0;
                                            }
                                            state.setTier(target);
                                            HammerStateHelper.syncHammerStackTier(player, target);
                                            HammerAdvancements.grantTierProgress(player, target);
                                            HammerStateHelper.syncToClient(player, false);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable(
                                                            "command.hammeringup.tier.set",
                                                            Component.translatable(target.getTranslationKey()).withStyle(target.getColor())
                                                    ),
                                                    false
                                            );
                                            return 1;
                                        })
                                )
                        )
        );
    }
}
