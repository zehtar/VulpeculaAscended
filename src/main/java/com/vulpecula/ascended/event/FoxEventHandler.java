package com.vulpecula.ascended.event;

import com.vulpecula.ascended.VulpeculaAscended;
import net.minecraft.world.entity.animal.Fox;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Temporary integration probe for the vanilla fox entity.
 *
 * <p>This handler is deliberately observational: it confirms that we can
 * detect vanilla foxes on the logical server without replacing the entity
 * or changing any of its AI goals.</p>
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

        VulpeculaAscended.LOGGER.info(
                "Detected vanilla fox: variant={}, uuid={}",
                fox.getVariant(),
                fox.getUUID()
        );
    }
}
