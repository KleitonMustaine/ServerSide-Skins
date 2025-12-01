package com.skinserver;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

public class SkinEventHandler {

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;

        EntityPlayerMP player = (EntityPlayerMP) event.player;

        // Exemplo 1: aplicar skin do Mojang
        SkinApplier.applySkin(player, player.getName());

        // Exemplo 2: aplicar skin custom de URL
        // SkinApplier.applyCustomSkinFromURL(player, "https://exemplo.com/sua_skin.png");
    }
}