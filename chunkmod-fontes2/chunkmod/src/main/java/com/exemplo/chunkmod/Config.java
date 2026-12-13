package com.exemplo.chunkmod;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Arquivo gerado em config/chunkmod-common.toml */
public class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue ENERGY_CAPACITY = B
            .comment("Capacidade máxima de energia da máquina (FE)")
            .defineInRange("energyCapacity", 1_000_000, 1_000, 2_000_000_000);

    public static final ModConfigSpec.IntValue MAX_RECEIVE = B
            .comment("Máximo de FE aceitos por tick")
            .defineInRange("maxReceivePerTick", 5_000, 1, 1_000_000_000);

    public static final ModConfigSpec.IntValue COST_PER_BLOCK = B
            .comment("FE consumidos por bloco quebrado")
            .defineInRange("costPerBlock", 200, 0, 1_000_000);

    public static final ModConfigSpec.IntValue BLOCKS_PER_TICK = B
            .comment("Máximo de blocos quebrados por tick")
            .defineInRange("blocksPerTick", 4, 1, 64);

    public static final ModConfigSpec.IntValue SCAN_PER_TICK = B
            .comment("Máximo de posições verificadas por tick (inclui ar). Valores altos podem causar lag")
            .defineInRange("scanPerTick", 512, 16, 8192);

    public static final ModConfigSpec.BooleanValue CLEAR_FLUIDS = B
            .comment("Se verdadeiro, remove água/lava sem custo de energia (sem drops)")
            .define("clearFluids", true);

    public static final ModConfigSpec SPEC = B.build();
}
