package com.vulpecula.ascended.item;

import com.vulpecula.ascended.VulpeculaAscended;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;

import java.util.function.Supplier;

/**
 * Registry for Vulpecula Ascended items.
 */
public final class ModItems {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, VulpeculaAscended.MOD_ID);

    public static final Supplier<Item> FOX_WHISTLE = ITEMS.register(
            "fox_whistle",
            () -> new FoxWhistleItem(new Item.Properties().stacksTo(1))
    );

    private ModItems() {
    }

    public static void register(final IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addToCreativeTab);
    }

    private static void addToCreativeTab(final BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(FOX_WHISTLE.get());
        }
    }
}
