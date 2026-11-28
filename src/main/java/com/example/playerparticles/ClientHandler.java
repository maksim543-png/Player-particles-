package com.example.playerparticles;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ClientHandler {
    private final RandomSource rnd = RandomSource.create();

    private record Choice(ParticleOptions particle, boolean atFeet) {}

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null || mc.isPaused()) return;
        if (!PPConfig.ENABLED.get()) return;
        if (!PPConfig.FIRST_PERSON.get() && mc.options.getCameraType().isFirstPerson()) return;
        if (player.isSpectator()) return;

        Choice choice = PPConfig.MODE.get() == PPConfig.Mode.MANUAL
                ? manualChoice()
                : autoChoice(player, level);
        if (choice == null) return;

        int count = PPConfig.DENSITY.get();
        double radius = PPConfig.RADIUS.get();
        double height = player.getBbHeight();

        for (int i = 0; i < count; i++) {
            double angle = rnd.nextDouble() * Math.PI * 2;
            double dist = rnd.nextDouble() * radius;
            double x = player.getX() + Math.cos(angle) * dist;
            double z = player.getZ() + Math.sin(angle) * dist;
            double y = player.getY() + (choice.atFeet() ? 0.1 : rnd.nextDouble() * height);
            level.addParticle(choice.particle(), x, y, z, 0.0, 0.02, 0.0);
        }
    }

    private Choice manualChoice() {
        ResourceLocation id = ResourceLocation.tryParse(PPConfig.MANUAL_PARTICLE.get());
        if (id == null) return null;
        var type = BuiltInRegistries.PARTICLE_TYPE.getValue(id);
        if (type instanceof SimpleParticleType simple) {
            return new Choice(simple, false);
        }
        return null;
    }

    private Choice autoChoice(LocalPlayer p, ClientLevel level) {
        Vec3 v = p.getDeltaMovement();
        boolean moving = v.horizontalDistance() > 0.03;

        if (p.isFallFlying()) return new Choice(ParticleTypes.END_ROD, false);
        if (p.isOnFire()) return new Choice(ParticleTypes.FLAME, false);
        if (p.isUnderWater()) return new Choice(ParticleTypes.BUBBLE, false);
        if (p.isInWater()) return moving ? new Choice(ParticleTypes.SPLASH, true) : null;
        if (p.isSprinting()) return new Choice(ParticleTypes.CLOUD, true);

        if (p.onGround() && moving) {
            BlockPos below = p.blockPosition().below();
            BlockState state = level.getBlockState(below);
            int color = state.getMapColor(level, below).col;
            if (color == 0) color = 0xFFFFFF;
            return new Choice(new DustParticleOptions(color, 0.8F), true);
        }

        if (!moving) return new Choice(ParticleTypes.END_ROD, false);
        return null;
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pp")
                .then(Commands.literal("toggle").executes(ctx -> {
                    boolean now = !PPConfig.ENABLED.get();
                    PPConfig.ENABLED.set(now);
                    say(ctx, "Particles: " + (now ? "on" : "off"));
                    return 1;
                }))
                .then(Commands.literal("auto").executes(ctx -> {
                    PPConfig.MODE.set(PPConfig.Mode.AUTO);
                    say(ctx, "Mode: auto");
                    return 1;
                }))
                .then(Commands.literal("manual")
                        .then(Commands.argument("particle", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                                        BuiltInRegistries.PARTICLE_TYPE.keySet(), builder))
                                .executes(ctx -> {
                                    ResourceLocation id = ResourceLocationArgument.getId(ctx, "particle");
                                    PPConfig.MANUAL_PARTICLE.set(id.toString());
                                    PPConfig.MODE.set(PPConfig.Mode.MANUAL);
                                    say(ctx, "Mode: manual, particle " + id);
                                    return 1;
                                }))));
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }
}
