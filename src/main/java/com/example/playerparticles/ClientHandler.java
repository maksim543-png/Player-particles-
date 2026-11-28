package com.example.playerparticles;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ClientHandler {
    public static final KeyMapping CYCLE_KEY = new KeyMapping(
            "key.playerparticles.cycle", InputConstants.KEY_R, "key.categories.playerparticles");

    private static final int LIFETIME = 4;

    private static final DustParticleOptions SKIN = new DustParticleOptions(0xB98765, 0.9F);
    private static final DustParticleOptions SHIRT = new DustParticleOptions(0x1FA3A3, 0.9F);
    private static final DustParticleOptions PANTS = new DustParticleOptions(0x3A2F8F, 0.9F);

    // centerX, halfWidthX, y0, y1, halfDepthZ
    private static final double[][] PARTS = {
            {0.0, 0.225, 1.35, 1.80, 0.225},        // head
            {0.0, 0.225, 0.675, 1.35, 0.1125},      // body
            {-0.3375, 0.1125, 0.675, 1.35, 0.1125}, // left arm
            {0.3375, 0.1125, 0.675, 1.35, 0.1125},  // right arm
            {-0.1125, 0.1125, 0.0, 0.675, 0.1125},  // left leg
            {0.1125, 0.1125, 0.0, 0.675, 0.1125}    // right leg
    };
    private static final int[] WEIGHTS = {3, 2, 1, 1, 1, 1};
    private static final DustParticleOptions[] COLORS = {SKIN, SHIRT, SKIN, SKIN, PANTS, PANTS};

    private final RandomSource rnd = RandomSource.create();
    private boolean hidden = false;

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_KEY);
    }

    // ---------------------------------------------------------------- tick

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            hidden = false;
            return;
        }

        while (CYCLE_KEY.consumeClick()) {
            PPConfig.Form next = switch (PPConfig.FORM.get()) {
                case OFF -> PPConfig.Form.SWARM;
                case SWARM -> PPConfig.Form.BLOCK;
                case BLOCK -> PPConfig.Form.BOAT;
                case BOAT -> PPConfig.Form.OFF;
            };
            PPConfig.FORM.set(next);
            player.displayClientMessage(Component.literal(formName(next)), true);
        }

        PPConfig.Form form = effectiveForm(player);
        if (form == PPConfig.Form.OFF || player.isSpectator()) {
            if (hidden) {
                player.setInvisible(false);
                hidden = false;
            }
            return;
        }

        player.setInvisible(true);
        hidden = true;

        if (mc.isPaused()) return;
        if (!PPConfig.FIRST_PERSON.get() && mc.options.getCameraType().isFirstPerson()) return;

        int count = PPConfig.DENSITY.get();
        double yaw = Math.toRadians(player.yBodyRot);
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        double px = player.getX();
        double pz = player.getZ();
        double baseY = player.getY();

        ParticleOptions blockOpt = null;
        if (form == PPConfig.Form.BLOCK) {
            blockOpt = new BlockParticleOption(ParticleTypes.BLOCK, disguiseBlock(player, level));
        } else if (form == PPConfig.Form.BOAT) {
            blockOpt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState());
            baseY += Math.max(0.0, player.getFluidHeight(FluidTags.WATER) - 0.15);
        }

        for (int i = 0; i < count; i++) {
            double lx;
            double ly;
            double lz;
            ParticleOptions opt;

            if (form == PPConfig.Form.SWARM) {
                int part = pickPart();
                double[] pt = PARTS[part];
                lx = pt[0] + (rnd.nextDouble() * 2 - 1) * pt[1];
                ly = pt[2] + rnd.nextDouble() * (pt[3] - pt[2]);
                lz = (rnd.nextDouble() * 2 - 1) * pt[4];
                opt = COLORS[part];
            } else if (form == PPConfig.Form.BLOCK) {
                // Куб 1x1x1: случайная точка на поверхности
                int face = rnd.nextInt(6);
                double sign = (face % 2 == 0) ? -0.5 : 0.5;
                double a = rnd.nextDouble() - 0.5;
                double b = rnd.nextDouble() - 0.5;
                if (face / 2 == 0) {
                    lx = sign; ly = 0.5 + b; lz = a;
                } else if (face / 2 == 1) {
                    lx = a; ly = 0.5 + sign; lz = b;
                } else {
                    lx = a; ly = 0.5 + b; lz = sign;
                }
                opt = blockOpt;
            } else {
                // Лодка: дно, борта и носы
                double r = rnd.nextDouble() * 3.33;
                double side = rnd.nextBoolean() ? 1.0 : -1.0;
                if (r < 1.26) {
                    lx = (rnd.nextDouble() - 0.5) * 0.9;
                    lz = (rnd.nextDouble() - 0.5) * 1.4;
                    ly = 0.08;
                } else if (r < 2.52) {
                    lx = side * 0.45;
                    lz = (rnd.nextDouble() - 0.5) * 1.4;
                    ly = 0.08 + rnd.nextDouble() * 0.45;
                } else {
                    lx = (rnd.nextDouble() - 0.5) * 0.9;
                    lz = side * 0.7;
                    ly = 0.08 + rnd.nextDouble() * 0.45;
                }
                opt = blockOpt;
            }

            double wx = px + lx * cos - lz * sin;
            double wz = pz + lx * sin + lz * cos;
            spawn(opt, wx, baseY + ly, wz);
        }
    }

    // ---------------------------------------------------------------- helpers

    private PPConfig.Form effectiveForm(LocalPlayer p) {
        PPConfig.Form f = PPConfig.FORM.get();
        if ((f == PPConfig.Form.SWARM || f == PPConfig.Form.BLOCK)
                && PPConfig.AUTO_BOAT.get() && p.isInWater()) {
            return PPConfig.Form.BOAT;
        }
        return f;
    }

    private BlockState disguiseBlock(LocalPlayer p, ClientLevel level) {
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof BlockItem bi) {
            BlockState s = bi.getBlock().defaultBlockState();
            if (!s.isAir()) return s;
        }
        BlockPos below = p.blockPosition().below();
        BlockState s = level.getBlockState(below);
        return s.isAir() ? Blocks.STONE.defaultBlockState() : s;
    }

    private int pickPart() {
        int r = rnd.nextInt(9);
        for (int i = 0; i < WEIGHTS.length; i++) {
            r -= WEIGHTS[i];
            if (r < 0) return i;
        }
        return WEIGHTS.length - 1;
    }

    private void spawn(ParticleOptions opt, double x, double y, double z) {
        Particle p = Minecraft.getInstance().particleEngine.createParticle(opt, x, y, z, 0.0, 0.0, 0.0);
        if (p != null) {
            if (opt instanceof BlockParticleOption) {
                p.setPower(0.0F);
            }
            p.setLifetime(LIFETIME);
        }
    }

    private static String formName(PPConfig.Form f) {
        return switch (f) {
            case OFF -> "Normal form";
            case SWARM -> "Swarm form";
            case BLOCK -> "Block form";
            case BOAT -> "Boat form";
        };
    }

    // ---------------------------------------------------------------- commands

    @SubscribeEvent
    public void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pp")
                .then(Commands.literal("off").executes(ctx -> setForm(ctx, PPConfig.Form.OFF)))
                .then(Commands.literal("swarm").executes(ctx -> setForm(ctx, PPConfig.Form.SWARM)))
                .then(Commands.literal("block").executes(ctx -> setForm(ctx, PPConfig.Form.BLOCK)))
                .then(Commands.literal("boat").executes(ctx -> setForm(ctx, PPConfig.Form.BOAT)))
                .then(Commands.literal("density")
                        .then(Commands.argument("n", IntegerArgumentType.integer(5, 400))
                                .executes(ctx -> {
                                    int n = IntegerArgumentType.getInteger(ctx, "n");
                                    PPConfig.DENSITY.set(n);
                                    say(ctx, "Density: " + n);
                                    return 1;
                                }))));
    }

    private static int setForm(CommandContext<CommandSourceStack> ctx, PPConfig.Form f) {
        PPConfig.FORM.set(f);
        say(ctx, formName(f));
        return 1;
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }
}
