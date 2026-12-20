package kurozato.hammeringup.item;

import kurozato.hammeringup.Hammeringup;
import kurozato.hammeringup.data.HammerTier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Hammeringup.MODID);

    public static final RegistryObject<Item> HAMMER = ITEMS.register("hammer",
            () -> new HammerItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> POT_BOOTS = ITEMS.register("pot_boots",
            () -> new PotBootsItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> IRON_HAMMER_UPGRADE = ITEMS.register("iron_hammer_upgrade",
            () -> new HammerUpgradeItem(HammerTier.IRON, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> DIAMOND_HAMMER_UPGRADE = ITEMS.register("diamond_hammer_upgrade",
            () -> new HammerUpgradeItem(HammerTier.DIAMOND, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> NETHERITE_HAMMER_UPGRADE = ITEMS.register("netherite_hammer_upgrade",
            () -> new HammerUpgradeItem(HammerTier.NETHERITE, new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> ULTIMATE_HAMMER_UPGRADE = ITEMS.register("ultimate_hammer_upgrade",
            () -> new HammerUpgradeItem(HammerTier.ULTIMATE, new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC)));

    private ModItems() {
    }

    public static void addCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(IRON_HAMMER_UPGRADE);
            event.accept(DIAMOND_HAMMER_UPGRADE);
            event.accept(NETHERITE_HAMMER_UPGRADE);
            event.accept(ULTIMATE_HAMMER_UPGRADE);
        }
    }
}
