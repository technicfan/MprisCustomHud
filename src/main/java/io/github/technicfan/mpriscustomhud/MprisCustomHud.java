package io.github.technicfan.mpriscustomhud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import io.github.technicfan.mpriscustomhud.config.Config;
import io.github.technicfan.mpriscustomhud.mod_support.ModSupport;
import io.github.technicfan.mpriscustomhud.mpris.AlbumArtManager;
import io.github.technicfan.mpriscustomhud.mpris.ConnectionManager;
import io.github.technicfan.mpriscustomhud.mpris.PlayerManager;

public class MprisCustomHud implements ClientModInitializer {
    public static final String MOD_ID = "mpriscustomhud";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final File CONFIG_FILE = FabricLoader.getInstance()
            .getConfigDir().resolve(MOD_ID + ".json").toFile();
    private static Config CONFIG = new Config();

    private static final String busPrefix = "org.mpris.MediaPlayer2.";

    @Override
    public void onInitializeClient() {
        loadConfig();
        AlbumArtManager.init(Minecraft.getInstance(), MOD_ID);

        try {
            ConnectionManager.init();
            PlayerManager.init(CONFIG);
        } catch (Exception e) {
            error(e.toString(), e.fillInStackTrace());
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
            PlayerManager.setPreferred(preferred);
            saveConfig();
        }
    }

    protected static void setOnlyPreferred(boolean onlyPreferred) {
        if (CONFIG.onlyPreferred != onlyPreferred) {
            CONFIG = CONFIG.setOnlyPreferred(onlyPreferred);
            PlayerManager.setOnlyPreferred(onlyPreferred);
            saveConfig();
        }
    }

    protected static String getPreferred() {
        return CONFIG.preferred.length() > 23 ? CONFIG.preferred.substring(23) : "None";
    }

    protected static boolean getOnlyPreferred() {
        return CONFIG.onlyPreferred;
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
