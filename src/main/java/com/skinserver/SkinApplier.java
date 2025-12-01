package com.skinserver;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.properties.Property;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.*;

import java.io.InputStreamReader;
import java.net.URL;
import java.util.Base64;

import static com.skinserver.SkinUtils.downloadBytes;


public class SkinApplier {

    public static void applySkin(EntityPlayerMP player, String username) {
        try {
            System.out.println("[SkinMod] Aplicando skin para " + username);

            // 1) TENTAR PEGAR DO CACHE
            SkinCache.CachedSkin cached = SkinCache.get(username);

            if (cached != null && cached.isValid()) {
                System.out.println("[SkinMod] Usando skin do cache para " + username);
                new EmulateReconnectHandler(player).emulateReconnect(cached.value, cached.signature);
                return;
            }

            // 2) SE NÃO TEM CACHE → BAIXAR UUID
            URL url = new URL("https://api.mojang.com/users/profiles/minecraft/" + username);
            JsonObject profile = new JsonParser().parse(new InputStreamReader(url.openStream())).getAsJsonObject();

            if (!profile.has("id")) {
                System.out.println("[SkinMod] Não encontrou UUID para " + username);
                return;
            }

            String uuid = profile.get("id").getAsString();

            // 3) BAIXAR SKIN NO SESSION SERVER
            URL tex = new URL("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false");
            JsonObject session = new JsonParser().parse(new InputStreamReader(tex.openStream())).getAsJsonObject();

            JsonObject props = session.getAsJsonArray("properties").get(0).getAsJsonObject();
            String value = props.get("value").getAsString();
            String sig = props.get("signature").getAsString();

            // 4) SALVAR NO CACHE
            SkinCache.put(username, value, sig);
            System.out.println("[SkinMod] Skin salva no cache: " + username);

            // 5) APLICAR NO PLAYER
            new EmulateReconnectHandler(player).emulateReconnect(value, sig);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String generateTextureBase64(byte[] skinBytes) {
        try {
            String encodedImage = Base64.getEncoder().encodeToString(skinBytes);

            // JSON EXATO QUE O MINECRAFT ESPERA
            String json = "{"
                    + "\"textures\":{"
                    + "\"SKIN\":{"
                    + "\"url\":\"data:image/png;base64," + encodedImage + "\""
                    + "}"
                    + "}"
                    + "}";

            return Base64.getEncoder().encodeToString(json.getBytes("UTF-8"));
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    public static void applyCustomSkinFromURL(EntityPlayerMP player, String url) {
        try {
            System.out.println("[SkinMod] Baixando skin da URL: " + url);

            // 1) tenta construir a base64 usando a URL direta (sem baixar)
            String base64UsingUrl = SkinUtils.generateTextureBase64FromUrl(url);
            if (base64UsingUrl != null) {
                // opcional: testa rapidamente se o json/base64 tem tamanho razoável
                System.out.println("[SkinMod] Gerado base64 usando URL direta, tamanho=" + base64UsingUrl.length());
                // Salva e aplica
                SkinCache.put(url, base64UsingUrl, "");
                applySkinProperties(player, base64UsingUrl, "");
                new EmulateReconnectHandler(player).emulateReconnect(base64UsingUrl, "");
                System.out.println("[SkinMod] Applied skin using remote URL for " + url);
                return;
            }

            // 2) se preferir baixar a imagem para embutir:
            byte[] imageBytes = downloadBytes(url);
            if (imageBytes == null) {
                System.out.println("[SkinMod] Erro ao baixar a imagem!");
                return;
            }

            // 3) diagnóstico: verificar se os bytes têm header PNG
            if (isPng(imageBytes)) {
                System.out.println("[SkinMod] Arquivo parece ser PNG (magic bytes ok). tamanho=" + imageBytes.length);
            } else {
                System.out.println("[SkinMod] AVISO: arquivo NÃO parece ser PNG — primeiros bytes: " + bytesToHex(imageBytes, 8));
            }

            // 4) gerar base64 embutido
            String base64 = SkinUtils.generateTextureBase64FromImageBytes(imageBytes);
            if (base64 == null) {
                System.out.println("[SkinMod] Erro ao gerar textura base64!");
                return;
            }

            // 5) salvar e aplicar
            SkinCache.put(url, base64, "");
            applySkinProperties(player, base64, "");
            new EmulateReconnectHandler(player).emulateReconnect(base64, "");

            System.out.println("[SkinMod] Skin custom carregada com sucesso (embedded).");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean isPng(byte[] b) {
        if (b == null || b.length < 8) return false;
        // PNG signature: 89 50 4E 47 0D 0A 1A 0A
        return (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private static String bytesToHex(byte[] b, int len) {
        StringBuilder sb = new StringBuilder();
        int n = Math.min(len, b.length);
        for (int i = 0; i < n; i++) {
            sb.append(String.format("%02X ", b[i]));
        }
        return sb.toString().trim();
    }


    // Aplica a textura no GameProfile
    private static void applySkinProperties(EntityPlayerMP player, String value, String sig) {
        player.getGameProfile().getProperties().removeAll("textures");
        player.getGameProfile().getProperties().put("textures", new Property("textures", value, sig));
        System.out.println("[SkinMod] Texturas aplicadas no GameProfile!");
    }

    // Força o cliente a recarregar o modelo e skin
    public static void refreshPlayer(EntityPlayerMP player) {
        // Remove da tablist
        player.connection.sendPacket(new SPacketPlayerListItem(SPacketPlayerListItem.Action.REMOVE_PLAYER, player));

        // Agendar atualização
        player.getServerWorld().addScheduledTask(() -> {
            // Adiciona de volta na tablist
            player.connection.sendPacket(new SPacketPlayerListItem(SPacketPlayerListItem.Action.ADD_PLAYER, player));

            // Atualiza outros jogadores
            for (EntityPlayerMP other : player.getServerWorld().getMinecraftServer().getPlayerList().getPlayers()) {
                if (other != player) {
                    other.connection.sendPacket(new SPacketDestroyEntities(player.getEntityId()));
                    other.connection.sendPacket(new SPacketSpawnPlayer(player));
                }
            }

            // Atualiza metadata do jogador
            player.connection.sendPacket(new SPacketEntityMetadata(player.getEntityId(), player.getDataManager(), true));

            System.out.println("[SkinMod] Skin atualizada sem perder inventário!");
        });
    }
}
