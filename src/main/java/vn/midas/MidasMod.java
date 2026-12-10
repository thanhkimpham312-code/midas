package vn.midas;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class MidasMod implements ModInitializer {
    public static final String MOD_ID = "midas";
    public static final ResourceLocation GAUNTLET_ID =
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "midas_gauntlet");
    public static final ResourceKey<Item> GAUNTLET_KEY = ResourceKey.create(Registries.ITEM, GAUNTLET_ID);

    public static final Item MIDAS_GAUNTLET = Registry.register(
            BuiltInRegistries.ITEM,
            GAUNTLET_KEY,
            new MidasGauntletItem(new Item.Properties().setId(GAUNTLET_KEY).rarity(Rarity.EPIC))
    );

    @Override
    public void onInitialize() {
        MidasSkywalk.register();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(MIDAS_GAUNTLET));
    }
}
