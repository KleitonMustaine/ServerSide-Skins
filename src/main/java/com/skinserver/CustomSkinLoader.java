package com.skinserver;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;

public class CustomSkinLoader {

    private static boolean serverStarted = false;
    private static final File SKIN_FOLDER = new File("custom_skins");

    /**
     * Inicia servidor HTTP interno para servir PNGs
     */
    public static void startLocalSkinServer() {
        if (serverStarted) return;

        try {
            SKIN_FOLDER.mkdirs();

            HttpServer server = HttpServer.create(new InetSocketAddress(8888), 0);

            server.createContext("/skins", exchange -> {
                String fileName = exchange.getRequestURI().getPath().replace("/skins/", "");
                File file = new File(SKIN_FOLDER, fileName);

                if (!file.exists()) {
                    exchange.sendResponseHeaders(404, -1);
                    exchange.close();
                    return;
                }

                byte[] data = Files.readAllBytes(file.toPath());
                exchange.sendResponseHeaders(200, data.length);
                exchange.getResponseBody().write(data);
                exchange.close();
            });

            server.start();
            serverStarted = true;

            System.out.println("[SkinMod] Servidor interno iniciado em http://127.0.0.1:8888/skins/");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Baixa PNG da URL e salva local
     */
    public static File downloadAndSavePNG(String url, String playerName) {
        try {
            URL u = new URL(url);
            InputStream in = u.openStream();

            File outFile = new File(SKIN_FOLDER, playerName + ".png");
            Files.copy(in, outFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            in.close();
            return outFile;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Gera JSON no formato Mojang
     */
    private static String generateTextureJSON(String playerName, String skinURL) {
        JsonObject root = new JsonObject();

        root.addProperty("timestamp", System.currentTimeMillis());
        root.addProperty("profileId", playerName + "000000000000");
        root.addProperty("profileName", playerName);

        JsonObject textures = new JsonObject();
        JsonObject skin = new JsonObject();

        skin.addProperty("url", skinURL);
        textures.add("SKIN", skin);

        root.add("textures", textures);

        return root.toString();
    }

    /**
     * Converte JSON → base64 (value do Property)
     */
    private static String toBase64(String json) {
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Função principal que retorna a textura base64 da skin
     */
    public static String getTextureFromURL(String playerName, String imageURL) {
        try {
            // 1. Garante servidor interno rodando
            startLocalSkinServer();

            // 2. Baixar PNG
            File img = downloadAndSavePNG(imageURL, playerName);
            if (img == null) {
                System.out.println("[SkinMod] Falha ao baixar PNG");
                return null;
            }

            // 3. URL interna do PNG
            String localURL = "http://127.0.0.1:8888/skins/" + playerName + ".png";

            // 4. Gerar JSON Mojang
            String json = generateTextureJSON(playerName, localURL);

            // 5. Converter para base64 final
            return toBase64(json);

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
