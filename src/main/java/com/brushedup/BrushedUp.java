package com.brushedup;

import com.brushedup.item.BrushEvents;
import com.brushedup.item.BrushTier;
import com.brushedup.item.TieredBrushItem;
import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(BrushedUp.MODID)
public final class BrushedUp {
    public static final String MODID = "brushedup";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> IRON_BRUSH = registerBrush("iron_brush", BrushTier.IRON);
    public static final RegistryObject<Item> GOLDEN_BRUSH = registerBrush("golden_brush", BrushTier.GOLD);
    public static final RegistryObject<Item> DIAMOND_BRUSH = registerBrush("diamond_brush", BrushTier.DIAMOND);
    public static final RegistryObject<Item> NETHERITE_BRUSH = registerBrush("netherite_brush", BrushTier.NETHERITE);

    private static RegistryObject<Item> registerBrush(String name, BrushTier tier) {
        return ITEMS.register(name, () -> {
            Item.Properties props = new Item.Properties()
                    .setId(ITEMS.key(name))
                    .durability(tier.durability());
            if (tier.fireResistant()) {
                props = props.fireResistant();
            }
            return new TieredBrushItem(tier, props);
        });
    }

    public BrushedUp(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        ITEMS.register(modBusGroup);
        BuildCreativeModeTabContentsEvent.BUS.addListener(BrushedUp::addCreative);
        BrushEvents.register();
    }

    // Put the new brushes in the Tools & Utilities tab
    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(IRON_BRUSH);
            event.accept(GOLDEN_BRUSH);
            event.accept(DIAMOND_BRUSH);
            event.accept(NETHERITE_BRUSH);
        }
    }
}
