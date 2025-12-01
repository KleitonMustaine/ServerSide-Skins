package com.skinserver;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.network.play.server.*;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraft.world.GameType;

import java.util.Collections;
import java.util.Set;

public class EmulateReconnectHandler {

    private final EntityPlayerMP player;
    private final WorldServer world;
    private final int dimensionId;
    private final WorldType worldType;
    private final GameType gameType;
    private final Set<EntityPlayerMP> seenBy;

    public EmulateReconnectHandler(EntityPlayerMP player) {
        this.player = player;
        this.world = player.getServerWorld();
        this.dimensionId = player.dimension;
        this.worldType = world.getWorldType();
        this.gameType = player.interactionManager.getGameType();
        this.seenBy = (Set<EntityPlayerMP>) world.getEntityTracker().getTrackingPlayers(player);
    }

    public void emulateReconnect(String skinValue, String skinSignature) {
        // 1 — Atualiza a skin
        player.getGameProfile().getProperties().removeAll("textures");
        player.getGameProfile().getProperties().put("textures", new com.mojang.authlib.properties.Property("textures", skinValue, skinSignature));

        // 2 — Remove/adiciona da tablist
        player.getServerWorld().getMinecraftServer().getPlayerList().sendPacketToAllPlayers(new SPacketPlayerListItem(SPacketPlayerListItem.Action.REMOVE_PLAYER, player));
        player.getServerWorld().getMinecraftServer().getPlayerList().sendPacketToAllPlayers(new SPacketPlayerListItem(SPacketPlayerListItem.Action.ADD_PLAYER, player));

        // 3 — Fake respawn para recarregar skin
        player.connection.sendPacket(new SPacketRespawn(dimensionId, world.getDifficulty(), worldType, gameType));

        // 4 — Remove e adiciona de volta no mundo
        world.removeEntity(player);
        player.isDead = false;
        player.setWorld(world);
        world.spawnEntity(player);

        // 5 — Atualiza habilidades
        PlayerCapabilities abilities = player.capabilities;
        player.connection.sendPacket(new SPacketPlayerAbilities(abilities));

        // 6 — Atualiza posição e rotação
        double x = player.posX, y = player.posY, z = player.posZ;
        float yaw = player.rotationYaw, pitch = player.rotationPitch;
        float headYaw = player.rotationYawHead;
        player.setLocationAndAngles(x, y, z, yaw, pitch);
        player.setRotationYawHead(headYaw);
        player.connection.sendPacket(new SPacketPlayerPosLook(x, y, z, yaw, pitch, Collections.emptySet(), 0));

        int headRotation = MathHelper.floor(player.getRotationYawHead() * 256.0F / 360.0F);
        this.seenBy.forEach(other -> other.connection.sendPacket(new SPacketEntityHeadLook(player, (byte) headRotation)));

        // 7 — Sincroniza inventário
        player.getServerWorld().getMinecraftServer().getPlayerList().syncPlayerInventory(player);
    }
}
