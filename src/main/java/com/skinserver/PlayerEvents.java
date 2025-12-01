package com.skinserver;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraft.entity.player.EntityPlayerMP;

@Mod.EventBusSubscriber
public class PlayerEvents {

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {

        if (!(event.player instanceof EntityPlayerMP)) return;

        EntityPlayerMP player = (EntityPlayerMP) event.player;

        player.getServerWorld().addScheduledTask(() -> {

            SkinApplier.applySkin(player, player.getName());
        });

        SkinCache.CachedSkin cached = SkinCache.get(player.getName());
        if (cached != null) {
            new EmulateReconnectHandler(player).emulateReconnect(cached.value, cached.signature);
        }

        System.out.println("[SkinMod] Player entrou: " + player.getName());

    }
}

