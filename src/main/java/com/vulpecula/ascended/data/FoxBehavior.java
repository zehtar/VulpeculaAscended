package com.vulpecula.ascended.data;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * High-level companion behavior stored independently from vanilla fox AI.
 */
public enum FoxBehavior implements StringRepresentable {
    WILD("wild"),
    FOLLOW("follow"),
    SIT("sit"),
    ROAM("roam");

    public static final Codec<FoxBehavior> CODEC = StringRepresentable.fromEnum(FoxBehavior::values);

    private final String name;

    FoxBehavior(final String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
