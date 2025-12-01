package com.skinserver;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.entity.player.EntityPlayerMP;

public class ClearSkin {
    public static void clearskin(EntityPlayerMP player) {
        GameProfile profile = player.getGameProfile();

        profile.getProperties().removeAll("textures");

        Property original = null;
        if (original != null) {
            profile.getProperties().put("textures", original);
        }


        System.out.println("Skin has been cleared");

    }
}