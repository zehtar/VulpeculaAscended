package com.vulpecula.ascended;

import com.mojang.logging.LogUtils;
import com.vulpecula.ascended.event.FoxEventHandler;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

/**
 * Main entry point for Vulpecula Ascended.
 *
 * <p>The first development milestone intentionally keeps the mod minimal:
 * it verifies mod loading and the common/server event lifecycle before
 * fox behavior is changed.</p>
 */
@Mod(VulpeculaAscended.MOD_ID)
public final class VulpeculaAscended {
    public static final String MOD_ID = "vulpecula_ascended";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VulpeculaAscended(IEventBus modEventBus) {
        modEventBus.addListener(this::onCommonSetup);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(FoxEventHandler::onEntityJoinLevel);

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
