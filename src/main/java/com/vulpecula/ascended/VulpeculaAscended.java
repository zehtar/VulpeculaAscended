package com.vulpecula.ascended;

import com.mojang.logging.LogUtils;
import com.vulpecula.ascended.data.ModAttachments;
import com.vulpecula.ascended.event.FoxEventHandler;
import com.vulpecula.ascended.item.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

/**
 * Main entry point for Vulpecula Ascended.
 */
@Mod(VulpeculaAscended.MOD_ID)
public final class VulpeculaAscended {
    public static final String MOD_ID = "vulpecula_ascended";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VulpeculaAscended(IEventBus modEventBus) {
        modEventBus.addListener(this::onCommonSetup);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(FoxEventHandler::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(FoxEventHandler::onFoxInteract);
        NeoForge.EVENT_BUS.addListener(FoxEventHandler::onEntityTick);

        ModAttachments.register(modEventBus);
        ModItems.register(modEventBus);

        LOGGER.info("Vulpecula Ascended is loading.");
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Vulpecula Ascended common setup completed.");
    }

    @SubscribeEvent
    public void onServerStarting(final ServerStartingEvent event) {
        LOGGER.info("Vulpecula Ascended is active on the server.");
    }
}
