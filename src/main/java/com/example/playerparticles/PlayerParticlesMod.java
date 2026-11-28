package com.example.playerparticles;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(PlayerParticlesMod.MODID)
public class PlayerParticlesMod {
    public static final String MODID = "playerparticles";

    public PlayerParticlesMod(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, PPConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.register(new ClientHandler());
            context.getModEventBus().addListener(ClientHandler::registerKeys);
        }
    }
}
