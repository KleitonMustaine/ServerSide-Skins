package com.skinserver;

import com.mojang.authlib.properties.Property;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import com.skinserver.ClearSkin;

public class SkinCommand extends CommandBase {

    @Override
    public String getName() {
        return "skin";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/skin <set|clear> <name|URL>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) {

        // Primeiro: pegar o player
        if (!(sender instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) sender;

        if (args.length == 0) {
            player.sendMessage(new TextComponentString("Use: /skin set <name|URL> or /skin clear"));
            return;
        }

        // /skin set <nome|URL>
        if (args[0].equalsIgnoreCase("set")) {
            if (args.length != 2) {
                player.sendMessage(new TextComponentString("Use: /skin set <name|URL>"));
                return;
            }

            String input = args[1];
            player.sendMessage(new TextComponentString("Loading skin..."));

            if (input.startsWith("http://") || input.startsWith("https://")) {
                String base64 = CustomSkinLoader.getTextureFromURL(player.getName(), input);

                if (base64 == null) {
                    player.sendMessage(new TextComponentString("Failed to load skin from URL"));
                    return;
                }

                // aplica a skin no player
                player.getGameProfile().getProperties().removeAll("textures");
                player.getGameProfile().getProperties().put("textures",
                        new Property("textures", base64, ""));

                // força atualização sem perder inventário
                new EmulateReconnectHandler(player).emulateReconnect(base64, "");

                player.sendMessage(new TextComponentString("Skin from URL applied!"));
            } else {
                SkinApplier.applySkin(player, input);
            }
            return;
        }

        // /skin clear
        if (args[0].equalsIgnoreCase("clear")) {
            ClearSkin.clearskin(player);
            player.sendMessage(new TextComponentString("Skin Cleaned!"));
            return;
        }

        // Comando inválido
        player.sendMessage(new TextComponentString("Use: /skin set <name|URL> or /skin clear"));
    }
}
