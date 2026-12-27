package dev.kisuny.dormant_treasures;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TreasuresConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue WRAP_LOOT = BUILDER
            .comment("Put treasures found in loot into a shell. The item tag of every tier lists its treasures.")
            .define("wrap_loot", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}
