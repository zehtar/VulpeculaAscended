package com.vulpecula.ascended.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Persistent mod data attached to a vanilla fox.
 */
public record FoxData(
        String ownerUuid,
        String tamingPlayerUuid,
        int tamingProgress,
        int requiredTamingProgress,
        int familiarityTicks,
        FoxBehavior behavior
) {
    public static final FoxData EMPTY = new FoxData(null, null, 0, 0, 0, FoxBehavior.WILD);

    public static final Codec<FoxData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("owner_uuid")
                    .forGetter(data -> Optional.ofNullable(data.ownerUuid())),
            Codec.STRING.optionalFieldOf("taming_player_uuid")
                    .forGetter(data -> Optional.ofNullable(data.tamingPlayerUuid())),
            Codec.INT.optionalFieldOf("taming_progress", 0)
                    .forGetter(FoxData::tamingProgress),
            Codec.INT.optionalFieldOf("required_taming_progress", 0)
                    .forGetter(FoxData::requiredTamingProgress),
            Codec.INT.optionalFieldOf("familiarity_ticks", 0)
                    .forGetter(FoxData::familiarityTicks),
            FoxBehavior.CODEC.optionalFieldOf("behavior", FoxBehavior.WILD)
                    .forGetter(FoxData::behavior)
    ).apply(instance, (owner, player, progress, required, familiarity, behavior) ->
            new FoxData(owner.orElse(null), player.orElse(null), progress, required, familiarity, behavior)));

    public FoxData {
        if (ownerUuid != null && ownerUuid.isBlank()) {
            ownerUuid = null;
        }
        if (tamingPlayerUuid != null && tamingPlayerUuid.isBlank()) {
            tamingPlayerUuid = null;
        }

        tamingProgress = Math.max(0, tamingProgress);
        requiredTamingProgress = Math.max(0, requiredTamingProgress);
        familiarityTicks = Math.max(0, familiarityTicks);
        behavior = behavior == null ? FoxBehavior.WILD : behavior;
    }

    public boolean isTamed() {
        return ownerUuid != null;
    }

    public boolean hasTamingPlayer() {
        return tamingPlayerUuid != null;
    }

    public FoxData withTamingAttempt(final String playerUuid, final int progress, final int required) {
        return new FoxData(ownerUuid, playerUuid, progress, required, familiarityTicks, behavior);
    }

    public FoxData withFamiliarityTicks(final int ticks) {
        return new FoxData(ownerUuid, tamingPlayerUuid, tamingProgress,
                requiredTamingProgress, ticks, behavior);
    }

    public FoxData resetTaming() {
        return new FoxData(ownerUuid, null, 0, 0, 0, behavior);
    }

    public FoxData withOwner(final String newOwnerUuid) {
        return new FoxData(newOwnerUuid, null, 0, 0, 0, FoxBehavior.FOLLOW);
    }

    public FoxData withBehavior(final FoxBehavior newBehavior) {
        return new FoxData(ownerUuid, tamingPlayerUuid, tamingProgress,
                requiredTamingProgress, familiarityTicks, newBehavior);
    }
}
