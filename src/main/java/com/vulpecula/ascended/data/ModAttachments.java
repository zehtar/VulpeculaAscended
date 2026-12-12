package com.vulpecula.ascended.data;

import com.vulpecula.ascended.VulpeculaAscended;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Registry for data attached to existing vanilla entities.
 */
public final class ModAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, VulpeculaAscended.MOD_ID);

    public static final Supplier<AttachmentType<FoxData>> FOX_DATA = ATTACHMENT_TYPES.register(
            "fox_data",
            () -> AttachmentType.builder(() -> FoxData.EMPTY)
                    .serialize(FoxData.CODEC)
                    .build()
    );

    private ModAttachments() {
    }

    public static void register(final IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
