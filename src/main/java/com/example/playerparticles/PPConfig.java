package com.example.playerparticles;

import net.minecraftforge.common.ForgeConfigSpec;

public class PPConfig {
    public enum Form { OFF, SWARM, BLOCK, BOAT }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<Form> FORM;
    public static final ForgeConfigSpec.BooleanValue AUTO_BOAT;
    public static final ForgeConfigSpec.BooleanValue FIRST_PERSON;
    public static final ForgeConfigSpec.IntValue DENSITY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        FORM = b.comment("Current form: OFF, SWARM, BLOCK, BOAT").defineEnum("form", Form.SWARM);
        AUTO_BOAT = b.comment("Become a boat automatically when in water").define("autoBoat", true);
        FIRST_PERSON = b.comment("Spawn particles in first person view").define("firstPerson", false);
        DENSITY = b.comment("Particles per tick").defineInRange("density", 60, 5, 400);
        SPEC = b.build();
    }
}
