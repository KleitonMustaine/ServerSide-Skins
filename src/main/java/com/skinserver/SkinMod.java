package com.skinserver;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = SkinMod.MODID, name = SkinMod.NAME, version = SkinMod.VERSION, acceptableRemoteVersions = "*")
public class SkinMod {

    public static final String MODID = "skinmod";
    public static final String NAME = "Skin Server Mod";
    public static final String VERSION = "1.0";

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new PlayerEvents());
        MinecraftForge.EVENT_BUS.register(new SkinEventHandler());
        System.out.println("[SkinMod] Eventos registrados.");
    }

    @Mod.EventHandler
    public void serverLoad(FMLServerStartingEvent event) {
        event.registerServerCommand(new SkinCommand());
        System.out.println("[SkinMod] Comando /skin carregado.");
    }
}
