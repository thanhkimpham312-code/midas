package vn.midas;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class MidasMod implements ModInitializer {
    public static final String MOD_ID = "midas";
    public static final Identifier GAUNTLET_ID =
            Identifier.fromNamespaceAndPath(MOD_ID, "midas_gauntlet");
    public static final ResourceKey<Item> GAUNTLET_KEY =
            ResourceKey.create(Registries.ITEM, GAUNTLET_ID);

    public static final Item MIDAS_GAUNTLET = Registry.register(
            BuiltInRegistries.ITEM,
            GAUNTLET_KEY,
            new MidasGauntletItem(new Item.Properties()
                    .setId(GAUNTLET_KEY).stacksTo(1).rarity(Rarity.EPIC))
    );

    @Override
    public void onInitialize() {
        MidasSkywalk.register();

        // The gauntlet works as an offhand accessory, even with another item
        // selected in the main hand. Consume the interaction before vanilla
        // opens block/entity interfaces or uses the mainhand item.
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND ||
                    !player.getOffhandItem().is(MIDAS_GAUNTLET))
                return InteractionResult.PASS;
            return MidasGauntletItem.transmuteBlock(level, player,
                    player.getOffhandItem(), hit.getBlockPos(), hit.getDirection());
        });

        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (hand != InteractionHand.MAIN_HAND ||
                    !player.getOffhandItem().is(MIDAS_GAUNTLET))
                return InteractionResult.PASS;
            return MidasGauntletItem.transmuteEntity(level, player,
                    player.getOffhandItem(), entity);
        });

        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (hand != InteractionHand.MAIN_HAND ||
                    !player.getOffhandItem().is(MIDAS_GAUNTLET))
                return InteractionResult.PASS;
            return MidasGauntletItem.transmuteAir(level, player,
                    player.getOffhandItem());
        });

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(MIDAS_GAUNTLET));
    }
}
