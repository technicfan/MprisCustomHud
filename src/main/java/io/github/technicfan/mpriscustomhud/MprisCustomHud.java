package io.github.technicfan.mpriscustomhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.net.ConnectException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import io.github.technicfan.mpriscustomhud.config.Config;
import io.github.technicfan.mpriscustomhud.source.PlayerManager;
import io.github.technicfan.mpriscustomhud.source.mpris.MprisPlayerManager;
import io.github.technicfan.mpriscustomhud.mod_support.ModSupport;

public class MprisCustomHud implements ClientModInitializer {
    public static final String MOD_ID = "mpriscustomhud";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final File CONFIG_FILE = FabricLoader.getInstance()
            .getConfigDir().resolve(MOD_ID + ".json").toFile();
    private static PlayerManager playerManager;
    private static Config CONFIG = new Config();

    private static final String busPrefix = "org.mpris.MediaPlayer2.";

    @Override
    public void onInitializeClient() {
        loadConfig();
        playerManager = new MprisPlayerManager();
        try {
            playerManager.setup(CONFIG);
        } catch (ConnectException e) {
            error("Could set up DBus connection", e);
            return;
        }

        Commands.register();
        for (String msg : ModSupport.register()) {
            log(msg);
        }
    }

    public static void log(String msg) {
        LOGGER.info("[MprisCustomHud] {}", msg);
    }

    public static void warn(String msg) {
        LOGGER.warn("[MprisCustomHud] {}", msg);
    }

    public static void error(String msg, Throwable error) {
        LOGGER.error(msg, error);
    }

    protected static void setPreferred(String preferred) {
        if (preferred.equals("None")) {
            preferred = "";
        }
        if (!CONFIG.preferred.equals(busPrefix + preferred)) {
            CONFIG = CONFIG.setPreferred(busPrefix + preferred);
            playerManager.setPreferred(preferred);
            saveConfig();
        }
    }

    protected static void setOnlyPreferred(boolean onlyPreferred) {
        if (CONFIG.onlyPreferred != onlyPreferred) {
            CONFIG = CONFIG.setOnlyPreferred(onlyPreferred);
            playerManager.setOnlyPreferred(onlyPreferred);
            saveConfig();
        }
    }

    protected static String getPreferred() {
        return CONFIG.preferred.length() > 23 ? CONFIG.preferred.substring(23) : "None";
    }

    protected static boolean getOnlyPreferred() {
        return CONFIG.onlyPreferred;
    }

    public static PlayerManager getPlayerManager() {
        return playerManager;
    }

    public static ResourceLocation getId(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void loadConfig() {
        if (CONFIG_FILE.exists()) {
            try {
                try (FileReader reader = new FileReader(CONFIG_FILE)) {
                    CONFIG = new Gson().fromJson(reader, Config.class);
                    log("Loaded config");
                }
            } catch (IOException e) {
                LOGGER.error(e.toString(), e.fillInStackTrace());
            }
        }
    }

    private static void saveConfig() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            writer.write(gson.toJson(CONFIG));
        } catch (IOException e) {
            LOGGER.error(e.toString(), e.fillInStackTrace());
        }
    }
}
