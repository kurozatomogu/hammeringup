package kurozato.hammeringup.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class HammeringupConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue DEBUG_LOGGING;

    public static final ForgeConfigSpec.DoubleValue BASE_LENGTH;
    public static final ForgeConfigSpec.DoubleValue MIN_LENGTH;
    public static final ForgeConfigSpec.DoubleValue MAX_LENGTH;
    public static final ForgeConfigSpec.DoubleValue EXTEND_SPEED;
    public static final ForgeConfigSpec.DoubleValue RETRACT_SPEED;
    public static final ForgeConfigSpec.DoubleValue SHIFT_RETRACT_SPEED;
    public static final ForgeConfigSpec.DoubleValue BASE_ANGULAR_SPEED;
    public static final ForgeConfigSpec.DoubleValue AIR_RETRACT_ROTATION_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue RETRACT_BOOST_DURATION_TICKS;
    public static final ForgeConfigSpec.DoubleValue YAW_FOLLOW_SPEED_MULTIPLIER;

    // Phase 2: Collision & Physics
    public static final ForgeConfigSpec.DoubleValue TIP_HOOK_RADIUS;
    public static final ForgeConfigSpec.DoubleValue ANCHOR_BREAK_MARGIN;
    public static final ForgeConfigSpec.DoubleValue PUSH_FORCE;
    public static final ForgeConfigSpec.DoubleValue PULL_UP_FORCE;
    public static final ForgeConfigSpec.DoubleValue RETRACT_PULL_FORCE;
    public static final ForgeConfigSpec.DoubleValue SHIFT_RETRACT_PULL_FORCE;
    public static final ForgeConfigSpec.DoubleValue SHIFT_RETRACT_MAX_UPWARD_SPEED;
    public static final ForgeConfigSpec.DoubleValue SHIFT_RETRACT_MIN_PULL_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue POGO_FORCE;
    public static final ForgeConfigSpec.DoubleValue POGO_MIN_ROTATION_FACTOR;
    public static final ForgeConfigSpec.IntValue POGO_MOMENTUM_WINDOW_TICKS;
    public static final ForgeConfigSpec.DoubleValue POGO_HORIZONTAL_FACTOR;
    public static final ForgeConfigSpec.DoubleValue EXTENDED_ROTATION_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue ROTATION_BOOST_FACTOR;
    public static final ForgeConfigSpec.IntValue IMPACT_BOOST_WINDOW_TICKS;
    public static final ForgeConfigSpec.DoubleValue MAX_PLAYER_SPEED;
    public static final ForgeConfigSpec.DoubleValue GROUNDED_DAMPING;
    public static final ForgeConfigSpec.DoubleValue AIR_DRAG;
    public static final ForgeConfigSpec.DoubleValue CLIMBABLE_LATCH_PULL_SPEED;
    public static final ForgeConfigSpec.DoubleValue CLIMBABLE_LATCH_HOLD_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue CLIMBABLE_LATCH_DETACH_PUSH;
    public static final ForgeConfigSpec.IntValue CLIMBABLE_LATCH_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.DoubleValue CLIMBABLE_SWING_RELEASE_ANGLE;

    // Phase 2: Water Physics
    public static final ForgeConfigSpec.DoubleValue WATER_ROTATION_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue WATER_SINK_ACCELERATION;
    public static final ForgeConfigSpec.DoubleValue WATER_MAX_SINK_SPEED;
    public static final ForgeConfigSpec.DoubleValue WATER_THRUST_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue WATER_BUOYANCY_ASSIST;

    // Phase 3 & 4: Boat Paddling & Jump
    public static final ForgeConfigSpec.DoubleValue BOAT_PADDLE_THRUST;
    public static final ForgeConfigSpec.DoubleValue BOAT_PADDLE_TURN_RATE;
    public static final ForgeConfigSpec.DoubleValue BOAT_PADDLE_DAMPING;
    public static final ForgeConfigSpec.DoubleValue BOAT_MAX_SPEED;
    public static final ForgeConfigSpec.DoubleValue BOAT_PUSH_FORCE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BOAT_HORIZONTAL_FORCE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BOAT_POGO_FORCE_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BOAT_MAX_VERTICAL_SPEED;
    public static final ForgeConfigSpec.DoubleValue BOAT_BREAK_FALL_HEIGHT;

    // Hammer Tiers (0=Stone, 1=Iron, 2=Diamond, 3=Netherite, 4=Ultimate)
    public static final ForgeConfigSpec.DoubleValue TIER_STONE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue TIER_IRON_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue TIER_NETHERITE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue TIER_ULTIMATE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue TIER_IRON_MAX_LENGTH_BONUS;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_MAX_LENGTH_BONUS;
    public static final ForgeConfigSpec.DoubleValue TIER_ULTIMATE_MAX_LENGTH_BONUS;
    public static final ForgeConfigSpec.DoubleValue TIER_IRON_ROTATION_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_ROTATION_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue TIER_ULTIMATE_ROTATION_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue TIER_IRON_ITEM_HOOK_BONUS;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_GRIP_BONUS;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_WATER_RESIST_REDUCTION;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_ROTATION_BOOST_BONUS;
    public static final ForgeConfigSpec.DoubleValue TIER_NETHERITE_POGO_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue TIER_STONE_ARMOR;
    public static final ForgeConfigSpec.DoubleValue TIER_IRON_ARMOR;
    public static final ForgeConfigSpec.DoubleValue TIER_DIAMOND_ARMOR;
    public static final ForgeConfigSpec.DoubleValue TIER_NETHERITE_ARMOR;
    public static final ForgeConfigSpec.DoubleValue TIER_ULTIMATE_ARMOR;

    // Phase 3: Mount Weight Penalty
    public static final ForgeConfigSpec.DoubleValue MOUNT_SPEED_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue MOUNT_JUMP_MULTIPLIER;

    // Phase 3: Hammer Combat
    public static final ForgeConfigSpec.DoubleValue ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue ATTACK_MIN_ANGULAR_SPEED;
    public static final ForgeConfigSpec.DoubleValue ATTACK_HITBOX_RADIUS;
    public static final ForgeConfigSpec.DoubleValue ATTACK_KNOCKBACK;

    // Phase 3: Sound Feedback
    public static final ForgeConfigSpec.BooleanValue SOUND_ENABLED;
    public static final ForgeConfigSpec.DoubleValue SOUND_VOLUME;

    // Item Hooking & Pickup
    public static final ForgeConfigSpec.BooleanValue ITEM_HOOK_ENABLED;
    public static final ForgeConfigSpec.DoubleValue ITEM_HOOK_RADIUS;

    // Phase 4: HUD & Debug
    public static final ForgeConfigSpec.BooleanValue MINIMAL_HUD_ENABLED;
    public static final ForgeConfigSpec.BooleanValue DEBUG_RENDER_ENABLED;
    public static final ForgeConfigSpec.BooleanValue DEBUG_HUD_ENABLED;

    public static final ForgeConfigSpec COMMON_SPEC;

    static {
        BUILDER.push("general");
        DEBUG_LOGGING = BUILDER
                .comment("Enable additional diagnostic logging.")
                .define("debugLogging", false);
        BUILDER.pop();

        BUILDER.push("hammer");
        BASE_LENGTH = BUILDER
                .comment("Default hammer handle length in blocks.")
                .defineInRange("baseLength", 2.5, 0.5, 10.0);
        MIN_LENGTH = BUILDER
                .comment("Minimum hammer handle length in blocks when holding Shift (shared across all tiers).")
                .defineInRange("minLength", 0.95, 0.5, 5.0);
        MAX_LENGTH = BUILDER
                .comment("Maximum hammer handle length in blocks when holding Space.")
                .defineInRange("maxLength", 4.0, 0.5, 12.0);
        EXTEND_SPEED = BUILDER
                .comment("Hammer extension speed in blocks per tick while holding Space.")
                .defineInRange("extendSpeed", 0.35, 0.01, 5.0);
        RETRACT_SPEED = BUILDER
                .comment("Hammer retraction speed in blocks per tick after releasing Space.")
                .defineInRange("retractSpeed", 0.45, 0.01, 5.0);
        SHIFT_RETRACT_SPEED = BUILDER
                .comment("Hammer retraction speed in blocks per tick while holding Shift (shared across all tiers).")
                .defineInRange("shiftRetractSpeed", 0.22, 0.01, 2.0);
        BASE_ANGULAR_SPEED = BUILDER
                .comment("Base hammer rotation speed in degrees per tick.")
                .defineInRange("baseAngularSpeed", 12.0, 0.5, 90.0);
        AIR_RETRACT_ROTATION_MULTIPLIER = BUILDER
                .comment("Temporary rotation speed multiplier when airborne and retracting (or right after retracting).")
                .defineInRange("airRetractRotationMultiplier", 1.6, 1.0, 5.0);
        RETRACT_BOOST_DURATION_TICKS = BUILDER
                .comment("Ticks after retraction during which the airborne rotation speed boost remains active.")
                .defineInRange("retractBoostDurationTicks", 6, 0, 40);
        YAW_FOLLOW_SPEED_MULTIPLIER = BUILDER
                .comment("Multiplier for planeYaw view-following speed. 1.0 matches 180 deg catch-up in the time of a 180 deg hammer half-rotation.")
                .defineInRange("yawFollowSpeedMultiplier", 1.0, 0.1, 5.0);
        BUILDER.pop();

        BUILDER.push("physics");
        TIP_HOOK_RADIUS = BUILDER
                .comment("Helper collision radius around the hammer tip for hooking onto block edges and ledges.")
                .defineInRange("tipHookRadius", 0.22, 0.05, 0.6);
        ANCHOR_BREAK_MARGIN = BUILDER
                .comment("Extra distance beyond maxLength before a grounded anchor automatically releases.")
                .defineInRange("anchorBreakMargin", 0.85, 0.1, 3.0);
        PUSH_FORCE = BUILDER
                .comment("Reaction impulse multiplier when rotating the hammer against terrain.")
                .defineInRange("pushForce", 0.45, 0.05, 3.0);
        PULL_UP_FORCE = BUILDER
                .comment("Additional upward lift multiplier when hooking and scooping on an upper ledge.")
                .defineInRange("pullUpForce", 1.35, 0.5, 4.0);
        RETRACT_PULL_FORCE = BUILDER
                .comment("Pull force multiplier toward the anchor when retracting (releasing Space) while hooked above shoulder.")
                .defineInRange("retractPullForce", 0.70, 0.05, 3.0);
        SHIFT_RETRACT_PULL_FORCE = BUILDER
                .comment("Gentle pull force multiplier toward the anchor while holding Shift to retract.")
                .defineInRange("shiftRetractPullForce", 0.28, 0.05, 1.5);
        SHIFT_RETRACT_MAX_UPWARD_SPEED = BUILDER
                .comment("Maximum upward pull speed allowed from Shift retract so it cannot act like a strong grapple.")
                .defineInRange("shiftRetractMaxUpwardSpeed", 0.22, 0.0, 1.0);
        SHIFT_RETRACT_MIN_PULL_DISTANCE = BUILDER
                .comment("Minimum distance in blocks from the anchor below which Shift retract stops pulling.")
                .defineInRange("shiftRetractMinPullDistance", 0.55, 0.1, 2.0);
        POGO_FORCE = BUILDER
                .comment("Repulsion impulse multiplier when extending (holding Space) while grounded.")
                .defineInRange("pogoForce", 1.35, 0.1, 5.0);
        POGO_MIN_ROTATION_FACTOR = BUILDER
                .comment("Minimum pogo force factor when stationary (zero angular velocity).")
                .defineInRange("pogoMinRotationFactor", 0.10, 0.0, 1.0);
        POGO_MOMENTUM_WINDOW_TICKS = BUILDER
                .comment("Ticks to retain recent peak angular velocity for rotation-dependent pogo energy.")
                .defineInRange("pogoMomentumWindowTicks", 6, 1, 20);
        POGO_HORIZONTAL_FACTOR = BUILDER
                .comment("Horizontal (X/Z) scaling factor applied to pogo repulsion to emphasize upward jumps.")
                .defineInRange("pogoHorizontalFactor", 0.40, 0.0, 1.5);
        EXTENDED_ROTATION_MULTIPLIER = BUILDER
                .comment("Rotation speed multiplier at maximum handle length (moment of inertia slowdown).")
                .defineInRange("extendedRotationMultiplier", 0.55, 0.1, 1.0);
        ROTATION_BOOST_FACTOR = BUILDER
                .comment("Additional impulse boost multiplier scaled by angular velocity ratio (|angularVelocity| / baseAngularSpeed).")
                .defineInRange("rotationBoostFactor", 0.45, 0.0, 3.0);
        IMPACT_BOOST_WINDOW_TICKS = BUILDER
                .comment("Ticks after striking terrain during which impact angular velocity contributes to rotational boost.")
                .defineInRange("impactBoostWindowTicks", 5, 0, 20);
        MAX_PLAYER_SPEED = BUILDER
                .comment("Maximum player speed in blocks per tick to prevent runaway acceleration.")
                .defineInRange("maxPlayerSpeed", 1.45, 0.3, 4.0);
        GROUNDED_DAMPING = BUILDER
                .comment("Velocity damping factor per tick while the hammer is grounded.")
                .defineInRange("groundedDamping", 0.90, 0.5, 1.0);
        AIR_DRAG = BUILDER
                .comment("Horizontal velocity drag factor per tick while airborne.")
                .defineInRange("airDrag", 0.985, 0.8, 1.0);
        CLIMBABLE_LATCH_PULL_SPEED = BUILDER
                .comment("Pull speed toward a ladder or vine block when latched with the hammer.")
                .defineInRange("climbableLatchPullSpeed", 0.28, 0.05, 1.0);
        CLIMBABLE_LATCH_HOLD_DISTANCE = BUILDER
                .comment("Target distance in blocks kept from a latched ladder or vine block.")
                .defineInRange("climbableLatchHoldDistance", 0.75, 0.2, 2.0);
        CLIMBABLE_LATCH_DETACH_PUSH = BUILDER
                .comment("Light push-off impulse applied when pressing Space to detach from a ladder or vine.")
                .defineInRange("climbableLatchDetachPush", 0.28, 0.0, 1.0);
        CLIMBABLE_LATCH_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown ticks after detaching from a ladder or vine before re-latching (6 ticks = 0.3s).")
                .defineInRange("climbableLatchCooldownTicks", 6, 2, 40);
        CLIMBABLE_SWING_RELEASE_ANGLE = BUILDER
                .comment("Cumulative hammer swing angle (degrees) while latched to a ladder or vine to release naturally.")
                .defineInRange("climbableSwingReleaseAngle", 55.0, 15.0, 180.0);
        BUILDER.pop();

        BUILDER.push("water");
        WATER_ROTATION_MULTIPLIER = BUILDER
                .comment("Hammer rotation speed multiplier while submerged in water.")
                .defineInRange("waterRotationMultiplier", 0.55, 0.1, 1.0);
        WATER_SINK_ACCELERATION = BUILDER
                .comment("Additional downward sinking acceleration per tick in water.")
                .defineInRange("waterSinkAcceleration", 0.025, 0.0, 0.2);
        WATER_MAX_SINK_SPEED = BUILDER
                .comment("Maximum downward sinking speed in blocks per tick in water (buoyancy cap).")
                .defineInRange("waterMaxSinkSpeed", 0.14, 0.02, 0.6);
        WATER_THRUST_MULTIPLIER = BUILDER
                .comment("Hammer push/pogo impulse multiplier while in water.")
                .defineInRange("waterThrustMultiplier", 1.25, 0.5, 3.0);
        WATER_BUOYANCY_ASSIST = BUILDER
                .comment("Extra upward buoyancy assist added when pushing upward with the hammer in water.")
                .defineInRange("waterBuoyancyAssist", 0.04, 0.0, 0.3);
        BUILDER.pop();

        BUILDER.push("boat");
        BOAT_PADDLE_THRUST = BUILDER
                .comment("Additional horizontal thrust multiplier when paddling water with the hammer from a boat.")
                .defineInRange("boatPaddleThrust", 0.55, 0.02, 3.0);
        BOAT_PADDLE_TURN_RATE = BUILDER
                .comment("Yaw steering torque multiplier when paddling off-center from a boat.")
                .defineInRange("boatPaddleTurnRate", 18.0, 1.0, 90.0);
        BOAT_PADDLE_DAMPING = BUILDER
                .comment("Horizontal velocity damping factor per tick applied while propelling a boat (higher = glides further).")
                .defineInRange("boatPaddleDamping", 0.97, 0.5, 1.0);
        BOAT_MAX_SPEED = BUILDER
                .comment("Maximum horizontal speed of a boat propelled by the hammer (blocks per tick).")
                .defineInRange("boatMaxSpeed", 1.35, 0.1, 3.0);
        BOAT_PUSH_FORCE_MULTIPLIER = BUILDER
                .comment("Multiplier applied to hammer rotation push/pull forces when riding a boat.")
                .defineInRange("boatPushForceMultiplier", 1.20, 0.1, 4.0);
        BOAT_HORIZONTAL_FORCE_MULTIPLIER = BUILDER
                .comment("Horizontal (X/Z) thrust multiplier for boat movement so rowing and jumping carry strong forward speed.")
                .defineInRange("boatHorizontalForceMultiplier", 1.60, 0.2, 5.0);
        BOAT_POGO_FORCE_MULTIPLIER = BUILDER
                .comment("Multiplier applied to hammer pogo repulsion forces when riding a boat.")
                .defineInRange("boatPogoForceMultiplier", 0.95, 0.1, 3.0);
        BOAT_MAX_VERTICAL_SPEED = BUILDER
                .comment("Maximum vertical speed of a boat launched by the hammer (blocks per tick).")
                .defineInRange("boatMaxVerticalSpeed", 1.15, 0.2, 3.0);
        BOAT_BREAK_FALL_HEIGHT = BUILDER
                .comment("Minimum fall height onto solid blocks (in blocks) that breaks a pot-mode player's boat.")
                .defineInRange("boatBreakFallHeight", 3.0, 1.0, 20.0);
        BUILDER.pop();

        BUILDER.push("tiers");
        TIER_STONE_DAMAGE = BUILDER
                .comment("Base melee damage for Tier 0 (Stone) hammer.")
                .defineInRange("tierStoneDamage", 5.0, 0.5, 50.0);
        TIER_IRON_DAMAGE = BUILDER
                .comment("Base melee damage for Tier 1 (Iron) hammer.")
                .defineInRange("tierIronDamage", 8.0, 0.5, 50.0);
        TIER_DIAMOND_DAMAGE = BUILDER
                .comment("Base melee damage for Tier 2 (Diamond) hammer.")
                .defineInRange("tierDiamondDamage", 15.0, 0.5, 60.0);
        TIER_NETHERITE_DAMAGE = BUILDER
                .comment("Base melee damage for Tier 3 (Netherite) hammer.")
                .defineInRange("tierNetheriteDamage", 20.0, 0.5, 80.0);
        TIER_ULTIMATE_DAMAGE = BUILDER
                .comment("Base melee damage for Tier 4 (Ultimate) hammer.")
                .defineInRange("tierUltimateDamage", 30.0, 0.5, 100.0);
        TIER_IRON_MAX_LENGTH_BONUS = BUILDER
                .comment("Extra max handle reach (blocks) for Iron tier.")
                .defineInRange("tierIronMaxLengthBonus", 0.4, 0.0, 4.0);
        TIER_DIAMOND_MAX_LENGTH_BONUS = BUILDER
                .comment("Extra max handle reach (blocks) for Diamond & Netherite tiers.")
                .defineInRange("tierDiamondMaxLengthBonus", 0.7, 0.0, 5.0);
        TIER_ULTIMATE_MAX_LENGTH_BONUS = BUILDER
                .comment("Extra max handle reach (blocks) for Ultimate tier.")
                .defineInRange("tierUltimateMaxLengthBonus", 1.2, 0.0, 6.0);
        TIER_IRON_ROTATION_MULTIPLIER = BUILDER
                .comment("Rotation and view-follow speed multiplier for Iron tier.")
                .defineInRange("tierIronRotationMultiplier", 1.10, 1.0, 2.0);
        TIER_DIAMOND_ROTATION_MULTIPLIER = BUILDER
                .comment("Rotation and view-follow speed multiplier for Diamond & Netherite tiers.")
                .defineInRange("tierDiamondRotationMultiplier", 1.15, 1.0, 2.5);
        TIER_ULTIMATE_ROTATION_MULTIPLIER = BUILDER
                .comment("Rotation and view-follow speed multiplier for Ultimate tier.")
                .defineInRange("tierUltimateRotationMultiplier", 1.20, 1.0, 2.5);
        TIER_IRON_ITEM_HOOK_BONUS = BUILDER
                .comment("Extra dropped-item hook detection radius (blocks) for Iron tier and above.")
                .defineInRange("tierIronItemHookBonus", 0.15, 0.0, 1.5);
        TIER_DIAMOND_GRIP_BONUS = BUILDER
                .comment("Extra tip hook grip radius (blocks) for Diamond tier and above.")
                .defineInRange("tierDiamondGripBonus", 0.10, 0.0, 0.5);
        TIER_DIAMOND_WATER_RESIST_REDUCTION = BUILDER
                .comment("Added to waterRotationMultiplier for Diamond tier and above (reduces underwater slowdown).")
                .defineInRange("tierDiamondWaterResistReduction", 0.15, 0.0, 0.45);
        TIER_DIAMOND_ROTATION_BOOST_BONUS = BUILDER
                .comment("Added to rotationBoostFactor for Diamond tier and above.")
                .defineInRange("tierDiamondRotationBoostBonus", 0.15, 0.0, 1.0);
        TIER_NETHERITE_POGO_MULTIPLIER = BUILDER
                .comment("Pogo force multiplier for Netherite tier and above.")
                .defineInRange("tierNetheritePogoMultiplier", 1.12, 1.0, 2.0);
        TIER_STONE_ARMOR = BUILDER
                .comment("Armor defense granted by Pot Boots at Tier 0 (Stone).")
                .defineInRange("tierStoneArmor", 5.0, 0.0, 30.0);
        TIER_IRON_ARMOR = BUILDER
                .comment("Armor defense granted by Pot Boots at Tier 1 (Iron).")
                .defineInRange("tierIronArmor", 8.0, 0.0, 30.0);
        TIER_DIAMOND_ARMOR = BUILDER
                .comment("Armor defense granted by Pot Boots at Tier 2 (Diamond).")
                .defineInRange("tierDiamondArmor", 12.0, 0.0, 30.0);
        TIER_NETHERITE_ARMOR = BUILDER
                .comment("Armor defense granted by Pot Boots at Tier 3 (Netherite).")
                .defineInRange("tierNetheriteArmor", 16.0, 0.0, 30.0);
        TIER_ULTIMATE_ARMOR = BUILDER
                .comment("Armor defense granted by Pot Boots at Tier 4 (Ultimate).")
                .defineInRange("tierUltimateArmor", 20.0, 0.0, 30.0);
        BUILDER.pop();

        BUILDER.push("mount");
        MOUNT_SPEED_MULTIPLIER = BUILDER
                .comment("Movement speed multiplier for living mounts ridden by a pot-mode player (e.g. 0.25 = 25% speed).")
                .defineInRange("mountSpeedMultiplier", 0.25, 0.05, 1.0);
        MOUNT_JUMP_MULTIPLIER = BUILDER
                .comment("Jump strength multiplier for living mounts ridden by a pot-mode player (e.g. 0.20 = 20% jump).")
                .defineInRange("mountJumpMultiplier", 0.20, 0.05, 1.0);
        BUILDER.pop();

        BUILDER.push("combat");
        ATTACK_DAMAGE = BUILDER
                .comment("Base melee damage dealt by swinging the hammer into entities (5.0 = stone sword).")
                .defineInRange("attackDamage", 5.0, 0.5, 30.0);
        ATTACK_MIN_ANGULAR_SPEED = BUILDER
                .comment("Minimum angular velocity (deg/tick) required for the hammer swing to deal damage.")
                .defineInRange("attackMinAngularSpeed", 6.0, 0.5, 60.0);
        ATTACK_HITBOX_RADIUS = BUILDER
                .comment("Collision inflation radius around the hammer tip sweep for entity hit detection.")
                .defineInRange("attackHitboxRadius", 0.45, 0.1, 1.5);
        ATTACK_KNOCKBACK = BUILDER
                .comment("Knockback impulse strength applied to entities hit by the hammer.")
                .defineInRange("attackKnockback", 0.55, 0.0, 3.0);
        BUILDER.pop();

        BUILDER.push("sound");
        SOUND_ENABLED = BUILDER
                .comment("Enable vanilla sound feedback for hammer impact, pogo, boat paddling, and mob hits.")
                .define("soundEnabled", true);
        SOUND_VOLUME = BUILDER
                .comment("Master volume multiplier for hammer sound effects.")
                .defineInRange("soundVolume", 0.85, 0.0, 2.0);
        BUILDER.pop();

        BUILDER.push("itemHook");
        ITEM_HOOK_ENABLED = BUILDER
                .comment("Allow hooking and retrieving dropped items with the tip of the hammer.")
                .define("itemHookEnabled", true);
        ITEM_HOOK_RADIUS = BUILDER
                .comment("Detection radius around the hammer tip sweep for hooking dropped items (in blocks).")
                .defineInRange("itemHookRadius", 0.75, 0.2, 2.5);
        BUILDER.pop();

        BUILDER.push("debug");
        MINIMAL_HUD_ENABLED = BUILDER
                .comment("Default OFF. When set to true, displays a minimal grounded/boost status indicator below the crosshair.")
                .define("minimalHudEnabled", false);
        DEBUG_RENDER_ENABLED = BUILDER
                .comment("Default OFF. When set to true, enables 3D debug line and tip marker rendering for the hammer.")
                .define("debugRenderEnabled", false);
        DEBUG_HUD_ENABLED = BUILDER
                .comment("Default OFF. When set to true, displays detailed numeric debug status below the crosshair.")
                .define("debugHudEnabled", false);
        BUILDER.pop();

        COMMON_SPEC = BUILDER.build();
    }

    private HammeringupConfig() {
    }
}
