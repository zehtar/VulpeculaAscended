package com.vulpecula.ascended.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Persistent mod data attached to a vanilla fox.
 *
 * @param ownerUuid UUID of the player who tamed this fox, or null while wild.
 * @param tamingProgress Current taming progress.
 * @param behavior Companion command state.
 */
public record FoxData(String ownerUuid, int tamingProgress, FoxBehavior behavior) {
    public static final FoxData EMPTY = new FoxData(null, 0, FoxBehavior.WILD);

    public static final Codec<FoxData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("owner_uuid")
                    .forGetter(data -> Optional.ofNullable(data.ownerUuid())),
            Codec.INT.optionalFieldOf("taming_progress", 0)
                    .forGetter(FoxData::tamingProgress),
            FoxBehavior.CODEC.optionalFieldOf("behavior", FoxBehavior.WILD)
                    .forGetter(FoxData::behavior)
    ).apply(instance, (owner, progress, behavior) ->
            new FoxData(owner.orElse(null), progress, behavior)));

    public FoxData {
        if (ownerUuid != null && ownerUuid.isBlank()) {
            ownerUuid = null;
        }

        tamingProgress = Math.max(0, tamingProgress);
        behavior = behavior == null ? FoxBehavior.WILD : behavior;
    }

    public boolean isTamed() {
        return ownerUuid != null;
    }

    public FoxData withOwner(final String newOwnerUuid) {
        return new FoxData(newOwnerUuid, tamingProgress, FoxBehavior.FOLLOW);
    }

    public FoxData withTamingProgress(final int newProgress) {
        return new FoxData(ownerUuid, newProgress, behavior);
    }

    public FoxData withBehavior(final FoxBehavior newBehavior) {
        return new FoxData(ownerUuid, tamingProgress, newBehavior);
    }
}
