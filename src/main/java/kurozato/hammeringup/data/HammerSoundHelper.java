package kurozato.hammeringup.data;

import kurozato.hammeringup.config.HammeringupConfig;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class HammerSoundHelper {
    private HammerSoundHelper() {
    }

    private static float getMasterVolume() {
        if (!HammeringupConfig.SOUND_ENABLED.get()) {
            return 0.0F;
        }
        return HammeringupConfig.SOUND_VOLUME.get().floatValue();
    }

    private static void playServerSound(Player player, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        if (player.level().isClientSide || volume <= 0.001F) {
            return;
        }
        player.level().playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /**
     * Plays a terrain impact sound scaled by angular velocity ratio (soft tap vs hard strike).
     */
    public static void playTerrainImpact(Player player, Vec3 impactPos, float absAngularSpeed) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        float baseSpeed = HammeringupConfig.BASE_ANGULAR_SPEED.get().floatValue();
        float ratio = baseSpeed > 0.01F ? Mth.clamp(absAngularSpeed / baseSpeed, 0.0F, 1.8F) : 0.0F;

        if (ratio >= 0.85F) {
            float vol = master * Mth.lerp((ratio - 0.85F) / 0.95F, 0.55F, 0.95F);
            float pitch = Mth.lerp(Mth.clamp(ratio / 1.6F, 0.0F, 1.0F), 0.95F, 0.72F);
            playServerSound(player, impactPos, SoundEvents.ANVIL_STEP, vol, pitch);
        } else {
            float vol = master * Mth.lerp(ratio / 0.85F, 0.30F, 0.65F);
            float pitch = Mth.lerp(ratio / 0.85F, 1.25F, 0.95F);
            playServerSound(player, impactPos, SoundEvents.STONE_HIT, vol, pitch);
        }
    }

    /**
     * Plays a punchy pogo jump sound when extending with significant rotational momentum.
     */
    public static void playStrongPogo(Player player, HammerState state, Vec3 anchorPos, float energyRatio) {
        if (state.getPogoSoundCooldownTicks() > 0) {
            return;
        }
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        float vol = master * Mth.clamp(0.45F + energyRatio * 0.35F, 0.45F, 1.0F);
        float pitch = Mth.clamp(1.05F + energyRatio * 0.25F, 1.0F, 1.45F);
        playServerSound(player, anchorPos, SoundEvents.PISTON_EXTEND, vol, pitch);
        if (energyRatio >= 0.9F) {
            playServerSound(player, anchorPos, SoundEvents.PLAYER_ATTACK_KNOCKBACK, vol * 0.75F, 0.95F);
        }
        state.setPogoSoundCooldownTicks(5);
    }

    /**
     * Plays a water paddle splash sound while rowing a boat with the hammer.
     */
    public static void playBoatPaddle(Player player, HammerState state, Vec3 splashPos, float speedRatio) {
        if (state.getPaddleSoundCooldownTicks() > 0) {
            return;
        }
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        float vol = master * Mth.clamp(0.50F + speedRatio * 0.35F, 0.45F, 1.0F);
        float pitch = Mth.clamp(0.85F + speedRatio * 0.25F, 0.80F, 1.25F);
        playServerSound(player, splashPos, SoundEvents.BOAT_PADDLE_WATER, vol, pitch);
        if (speedRatio >= 0.7F) {
            playServerSound(player, splashPos, SoundEvents.GENERIC_SPLASH, vol * 0.45F, 1.15F);
        }
        state.setPaddleSoundCooldownTicks(6);
    }

    /**
     * Plays a melee impact sound when the hammer strikes an entity.
     */
    public static void playMobHit(Player player, Vec3 hitPos) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        playServerSound(player, hitPos, SoundEvents.PLAYER_ATTACK_STRONG, master * 0.90F, 0.92F);
    }

    /**
     * Plays a light tactile sound when a dropped item is hooked by the hammer tip.
     */
    public static void playItemHook(Player player, Vec3 itemPos) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        playServerSound(player, itemPos, SoundEvents.FISHING_BOBBER_RETRIEVE, master * 0.55F, 1.25F);
        playServerSound(player, itemPos, SoundEvents.ITEM_PICKUP, master * 0.40F, 0.78F);
    }

    public static void playLavaImpact(Player player, Vec3 pos, float speedRatio) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        float vol = master * Mth.clamp(0.45F + speedRatio * 0.35F, 0.40F, 0.90F);
        playServerSound(player, pos, SoundEvents.LAVA_POP, vol, Mth.clamp(0.85F + speedRatio * 0.25F, 0.80F, 1.30F));
    }

    public static void playVoidHook(Player player, Vec3 pos) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        playServerSound(player, pos, SoundEvents.AMETHYST_BLOCK_CHIME, master * 0.65F, 1.35F);
        playServerSound(player, pos, SoundEvents.ENDERMAN_TELEPORT, master * 0.22F, 1.55F);
    }

    public static void playTierUpgrade(Player player, HammerTier tier) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        Vec3 pos = player.position().add(0.0, 1.0, 0.0);
        playServerSound(player, pos, SoundEvents.ANVIL_USE, master * 0.65F, 1.15F);
        if (tier.getLevel() >= HammerTier.NETHERITE.getLevel()) {
            playServerSound(player, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, master * 0.80F, 1.0F);
        } else {
            playServerSound(player, pos, SoundEvents.PLAYER_LEVELUP, master * 0.75F, 1.1F);
        }
    }

    public static void playClimbableLatch(Player player, Vec3 pos, boolean isLadder) {
        float master = getMasterVolume();
        if (master <= 0.0F) {
            return;
        }
        SoundEvent sound = isLadder ? SoundEvents.WOOD_HIT : SoundEvents.VINE_STEP;
        playServerSound(player, pos, sound, master * 0.45F, isLadder ? 1.15F : 1.05F);
    }
}
