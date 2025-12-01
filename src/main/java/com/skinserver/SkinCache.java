package com.skinserver;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.properties.Property;

import java.io.*;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class SkinCache {

    private static final File CACHE_FILE = new File("skin_cache.json");
    private static final Gson GSON = new Gson();

    // Expira cache após 24 horas
    private static final long CACHE_EXPIRATION = 24L * 60 * 60 * 1000;

    private static Map<String, CachedSkin> memoryCache = new HashMap<>();

    static {
        loadCache();
    }

    public static class CachedSkin {
        public String value;
        public String signature;
        public long timestamp;

        public CachedSkin(String value, String signature) {
            this.value = value;
            this.signature = signature;
            this.timestamp = System.currentTimeMillis();
        }

        // Verifica se o cache está expirado
        public boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_EXPIRATION;
        }

        // Verifica se o cache é válido
        public boolean isValid() {
            return value != null && !value.isEmpty();
        }

        public Property toProperty() {
            return new Property("textures", value, signature);
        }
    }

    /**
     * Retorna o cache do jogador, ou null se expirado/inválido
     */
    public static CachedSkin get(String name) {
        CachedSkin skin = memoryCache.get(name.toLowerCase());
        if (skin == null || skin.value == null || skin.value.isEmpty()) {
            return null; // indica que não tem skin válida
        }
        if (skin.signature == null) skin.signature = ""; // evita problemas com signature null
        return skin;
    }

    /**
     * Salva o cache do jogador
     */
    public static void put(String name, String value, String signature) {
        if (name == null || value == null) return;
        memoryCache.put(name.toLowerCase(), new CachedSkin(value, signature));
        saveCache();
    }

    /**
     * Remove o cache de um jogador
     */
    public static void remove(String name) {
        if (name != null && memoryCache.containsKey(name.toLowerCase())) {
            memoryCache.remove(name.toLowerCase());
            saveCache();
        }
    }

    private static void loadCache() {
        if (!CACHE_FILE.exists()) return;

        try (Reader reader = new FileReader(CACHE_FILE)) {
            Type type = new TypeToken<Map<String, CachedSkin>>(){}.getType();
            memoryCache = GSON.fromJson(reader, type);
            if (memoryCache == null) memoryCache = new HashMap<>();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void saveCache() {
        try (Writer writer = new FileWriter(CACHE_FILE)) {
            GSON.toJson(memoryCache, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Retorna a skin como Property pronta para aplicar no GameProfile
     */
    public static Property getProperty(String name) {
        CachedSkin cached = get(name);
        if (cached != null) return cached.toProperty();

        // fallback para skin padrão (pode ser a skin do Steve/Alex ou uma default)
        return new Property("textures", SkinUtils.DEFAULT_SKIN_VALUE, SkinUtils.DEFAULT_SKIN_SIGNATURE);
    }


}
