package io.github.technicfan.mpriscustomhud.mod_support;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.fabricmc.loader.api.FabricLoader;
import io.github.technicfan.mpriscustomhud.MprisCustomHud;
import io.github.technicfan.mpriscustomhud.source.PlayerInfo;

public class ModSupport {
    public static final Map<String, Function<PlayerInfo, String>> STRINGS = Map.ofEntries(
        Map.entry("busname", p -> p.id()),
        Map.entry("name", p -> p.name()),
        Map.entry("track", p -> p.metadata().track()),
        Map.entry("trackid", p -> p.metadata().trackid()),
        Map.entry("album", p -> p.metadata().album()),
        Map.entry("repeat", p -> p.repeat()),
        Map.entry("artist", p -> p.metadata().artist()),
        Map.entry("lyrics", p -> p.metadata().lyrics()),
        Map.entry("created_at", p -> p.metadata().created_at()),
        Map.entry("first_played", p -> p.metadata().first_played()),
        Map.entry("last_played", p -> p.metadata().last_played()),
        Map.entry("art_url", p -> p.metadata().art_url()),
        Map.entry("url", p -> p.metadata().url())
    );
    public static final Map<String, Function<PlayerInfo, Boolean>> BOOLEANS = Map.of(
        "shuffle", p -> p.shuffle(),
        "playing", p -> p.playing(),
        "exists", p -> !p.isEmpty(),
        "has_album_art", p -> p.metadata().album_art().exists()
    );
    public static final Map<String, Function<PlayerInfo, Number>> NUMBERS = Map.ofEntries(
        Map.entry("rate", p -> p.rate()),
        Map.entry("volume", p -> p.volume()),
        Map.entry("bpm", p -> p.metadata().bpm()),
        Map.entry("disc", p -> p.metadata().disc()),
        Map.entry("number", p -> p.metadata().number()),
        Map.entry("times_played", p -> p.metadata().times_played()),
        Map.entry("auto_rating", p -> p.metadata().auto_rating()),
        Map.entry("user_rating", p -> p.metadata().user_rating()),
        Map.entry("album_width", p -> p.metadata().album_art().width()),
        Map.entry("album_height", p -> p.metadata().album_art().height()),
        Map.entry("album_color", p -> p.metadata().album_art().color())
    );
    public static final Map<String, Function<PlayerInfo, Number>> TIMES = Map.of(
        "progress", p -> p.progress(),
        "duration", p -> p.metadata().duration(),
        "data_age", p -> p.isEmpty() ? 0 : p.metadata().data_age()
    );
    public static final Map<String, Supplier<List<String>>> LISTS = Map.of(
        "mpris_artists", () -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().metadata().artists(),
        "mpris_album_artists",
        () -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().metadata().album_artists(),
        "mpris_comments", () -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().metadata().comments(),
        "mpris_composers", () -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().metadata().composers(),
        "mpris_genres", () -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().metadata().genres(),
        "mpris_lyricists", () -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().metadata().lyricists()
    );

    public static Function<PlayerInfo, String> nullIfEmpty(Function<PlayerInfo, String> s) {
        return p -> {
            String v = s.apply(p);
            return v.isEmpty() ? null : v;
        };
    }

    public static List<String> register() {
        List<String> messages = new ArrayList<>();
        if (FabricLoader.getInstance().getModContainer("custom_hud").isPresent()) {
            String msg = CustomHudSupport.register();
            if (msg != null) {
                messages.add(msg);
            }
        }
        if (FabricLoader.getInstance().getModContainer("hudder").isPresent()) {
            String msg = HudderSupport.register();
            if (msg != null) {
                messages.add(msg);
            }
        }
        return messages;
    }
}
