package com.vulpecula.ascended.event;

import com.vulpecula.ascended.VulpeculaAscended;
import com.vulpecula.ascended.data.FoxData;
import com.vulpecula.ascended.data.ModAttachments;
import net.minecraft.world.entity.animal.Fox;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Initializes the persistent mod attachment on vanilla foxes.
 */
public final class FoxEventHandler {
    private FoxEventHandler() {
    }

    public static void onEntityJoinLevel(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }

        if (!(event.getEntity() instanceof Fox fox)) {
            return;
        }

        FoxData data = fox.getData(ModAttachments.FOX_DATA);
        VulpeculaAscended.LOGGER.debug(
                "Fox attachment ready: uuid={}, tamed={}, behavior={}",
                fox.getUUID(),
                data.isTamed(),
                data.behavior()
        );
    }
}
