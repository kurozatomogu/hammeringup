package kurozato.hammeringup.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class HammerParticleHelper {
    private HammerParticleHelper() {
    }

    public static void spawnTerrainImpact(
            Player player,
            Vec3 pos,
            @Nullable BlockPos blockPos,
            HammerState.SurfaceType surfaceType,
            float speedRatio
    ) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        switch (surfaceType) {
            case WATER -> {
                spawnWaterSplash(player, pos, speedRatio);
                return;
            }
            case LAVA -> {
                spawnLavaSplash(serverLevel, pos, speedRatio);
                return;
            }
            case VOID -> {
                spawnVoidHook(player, pos);
                return;
            }
            case SOLID, CLIMBABLE -> {
                // Handled below
            }
        }

        if (speedRatio < 0.45F) {
            return;
        }

        BlockState blockState = resolveBlockState(serverLevel, blockPos, pos);
        int debrisCount = Mth.clamp((int) (4 + speedRatio * 5), 4, 12);
        serverLevel.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                pos.x, pos.y, pos.z,
                debrisCount,
                0.14, 0.10, 0.14,
                0.12
        );

        if (speedRatio >= 0.85F) {
            int sparkCount = Mth.clamp((int) (3 + speedRatio * 3), 3, 8);
            serverLevel.sendParticles(
                    ParticleTypes.CRIT,
                    pos.x, pos.y, pos.z,
                    sparkCount,
                    0.12, 0.12, 0.12,
                    0.18
            );
        }
    }

    public static void spawnStrongPogo(
            Player player,
            Vec3 pos,
            @Nullable BlockPos blockPos,
            HammerState.SurfaceType surfaceType,
            float energyRatio
    ) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        switch (surfaceType) {
            case WATER -> serverLevel.sendParticles(
                    ParticleTypes.SPLASH,
                    pos.x, pos.y + 0.08, pos.z,
                    12,
                    0.25, 0.12, 0.25,
                    0.22
            );
            case LAVA -> {
                serverLevel.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 0.08, pos.z, 6, 0.20, 0.10, 0.20, 0.10);
                serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.08, pos.z, 8, 0.22, 0.12, 0.22, 0.08);
            }
            case VOID -> {
                serverLevel.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y, pos.z, 14, 0.22, 0.22, 0.22, 0.25);
                serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 6, 0.16, 0.16, 0.16, 0.10);
            }
            case SOLID, CLIMBABLE -> {
                BlockState blockState = resolveBlockState(serverLevel, blockPos, pos);
                serverLevel.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, blockState),
                        pos.x, pos.y, pos.z,
                        8,
                        0.18, 0.10, 0.18,
                        0.16
                );
            }
        }

        int critCount = Mth.clamp((int) (4 + energyRatio * 5), 4, 10);
        serverLevel.sendParticles(
                ParticleTypes.CRIT,
                pos.x, pos.y + 0.05, pos.z,
                critCount,
                0.18, 0.15, 0.18,
                0.22
        );
    }

    public static void spawnWaterSplash(Player player, Vec3 pos, float speedRatio) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int count = Mth.clamp((int) (5 + speedRatio * 6), 5, 14);
        serverLevel.sendParticles(
                ParticleTypes.SPLASH,
                pos.x, pos.y + 0.08, pos.z,
                count,
                0.22, 0.10, 0.22,
                0.15
        );
    }

    public static void spawnVoidHook(Player player, Vec3 pos) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y, pos.z, 10, 0.18, 0.18, 0.18, 0.20);
        serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 4, 0.12, 0.12, 0.12, 0.06);
    }

    public static void spawnTierUpgrade(Player player, HammerTier tier) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 pos = player.position().add(0.0, 1.0, 0.0);
        serverLevel.sendParticles(
                tier.canVoidHook() ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.END_ROD,
                pos.x, pos.y, pos.z,
                22,
                0.45, 0.55, 0.45,
                0.15
        );
    }

    public static void spawnBoatBreak(ServerLevel serverLevel, Vec3 pos) {
        serverLevel.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()),
                pos.x, pos.y + 0.35, pos.z,
                20,
                0.45, 0.25, 0.45,
                0.18
        );
    }

    private static void spawnLavaSplash(ServerLevel serverLevel, Vec3 pos, float speedRatio) {
        int lavaCount = Mth.clamp((int) (3 + speedRatio * 4), 3, 8);
        serverLevel.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 0.06, pos.z, lavaCount, 0.16, 0.08, 0.16, 0.08);
        serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.06, pos.z, 4, 0.16, 0.08, 0.16, 0.05);
    }

    private static BlockState resolveBlockState(ServerLevel level, @Nullable BlockPos blockPos, Vec3 fallbackPos) {
        BlockPos pos = blockPos != null ? blockPos : BlockPos.containing(fallbackPos);
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            state = level.getBlockState(pos.below());
        }
        return state.isAir() ? Blocks.STONE.defaultBlockState() : state;
    }
}
