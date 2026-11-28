package com.example.playerparticles;

import net.minecraftforge.common.ForgeConfigSpec;

public class PPConfig {
    public enum Mode { AUTO, MANUAL }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue FIRST_PERSON;
    public static final ForgeConfigSpec.EnumValue<Mode> MODE;
    public static final ForgeConfigSpec.ConfigValue<String> MANUAL_PARTICLE;
    public static final ForgeConfigSpec.IntValue DENSITY;
    public static final ForgeConfigSpec.DoubleValue RADIUS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENABLED = b.comment("Enable particles around the player").define("enabled", true);
        FIRST_PERSON = b.comment("Show particles in first person view").define("firstPerson", false);
        MODE = b.comment("AUTO - particles depend on the situation, MANUAL - always the chosen particle")
                .defineEnum("mode", Mode.AUTO);
        MANUAL_PARTICLE = b.comment("Particle ID for MANUAL mode, e.g. minecraft:end_rod")
                .define("manualParticle", "minecraft:end_rod");
        DENSITY = b.comment("How many particles per tick").defineInRange("density", 2, 1, 20);
        RADIUS = b.comment("Radius of the particle cloud around the player").defineInRange("radius", 0.8D, 0.1D, 4.0D);
        SPEC = b.build();
    }
}
