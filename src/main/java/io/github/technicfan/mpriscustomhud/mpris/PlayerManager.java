package io.github.technicfan.mpriscustomhud.mpris;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.exceptions.DBusExecutionException;
import org.freedesktop.dbus.handlers.AbstractPropertiesChangedHandler;
import org.freedesktop.dbus.interfaces.DBus;
import org.freedesktop.dbus.interfaces.DBusSigHandler;
import org.freedesktop.dbus.interfaces.DBus.NameOwnerChanged;
import org.freedesktop.dbus.interfaces.Properties.PropertiesChanged;

import io.github.technicfan.mpriscustomhud.config.Config;

public class PlayerManager {
    private static final String busPrefix = "org.mpris.MediaPlayer2.";

    private static ConcurrentHashMap<String, PlayerInfo> players = new ConcurrentHashMap<>();
    private static PlayerInfo currentPlayerInfo = PlayerInfo.EMPTY;
    private static Config CONFIG;

    public static void init(Config config) throws DBusException {
        CONFIG = config;
        loadPlayers(players);
        // listen for name owner changes to reset the values in case the player
        // terminates
        ConnectionManager.getInstance().addSigHandler(NameOwnerChanged.class, new NameOwnerChangedHandler());
        // listen for music Properties changess (like metadata, shuffle status, ...)
        ConnectionManager.getInstance().addSigHandler(PropertiesChanged.class, new PropChangedHandler());
        // listen for progress jumps
        ConnectionManager.getInstance().addSigHandler(Player.Seeked.class, new SeekedHandler());
    }

    private static void loadPlayers(ConcurrentHashMap<String, PlayerInfo> players) {
        for (String name : ConnectionManager.getInstance().names()) {
            if (name.startsWith(busPrefix)) {
                PlayerInfo player = PlayerInfo.of(name, true);
                if (name.equals(CONFIG.preferred)
                        || (currentPlayerInfo.isEmpty() && !CONFIG.onlyPreferred)) {
                    currentPlayerInfo = player;
                }
                players.put(name, player);
                CompletableFuture.runAsync(() -> {
                    PlayerInfo updatedPlayer = AlbumArtManager.getInstance().loadAlbumArt(player);
                    players.put(name, updatedPlayer);
                    if (player == currentPlayerInfo) {
                        currentPlayerInfo = updatedPlayer;
                    }
                });
            }
        }
    }

    public static PlayerInfo getPlayerInfo(String name) {
        return players.get(name.length() > 23 ? name : busPrefix + name);
    }

    public static PlayerInfo getPlayerInfoOrEmpty(String name) {
        return players.getOrDefault(name.length() > 23 ? name : busPrefix + name, PlayerInfo.EMPTY);
    }

    public static PlayerInfo getCurrentPlayerInfo() {
        return currentPlayerInfo;
    }

    public static List<String> getAvailablePlayers() {
        return players.keySet().stream().map(s -> s.substring(23)).toList();
    }

    public static List<PlayerInfo> getPlayers() {
        return players.values().stream().toList();
    }

    public static String getCurrentPlayerName() {
        return currentPlayerInfo.isEmpty() ? "None" : currentPlayerInfo.name;
    }

    public static void setPreferred(String preferred) {
        if (preferred.equals("None")) {
            preferred = "";
        }
        if (!CONFIG.preferred.equals(busPrefix + preferred)) {
            CONFIG = CONFIG.setPreferred(busPrefix + preferred);
            if (players.containsKey(CONFIG.preferred)) {
                currentPlayerInfo = players.get(CONFIG.preferred);
            } else if (currentPlayerInfo.isEmpty()) {
                if (!CONFIG.onlyPreferred)
                    cyclePlayers();
            } else {
                if (CONFIG.onlyPreferred) {
                    currentPlayerInfo = PlayerInfo.EMPTY;
                }
            }
        }
    }

    public static void setOnlyPreferred(boolean onlyPreferred) {
        if (CONFIG.onlyPreferred != onlyPreferred) {
            CONFIG = CONFIG.setOnlyPreferred(onlyPreferred);
            if (!CONFIG.preferred.equals(currentPlayerInfo.busname)) {
                if (players.containsKey(CONFIG.preferred)) {
                    currentPlayerInfo = players.get(CONFIG.preferred);
                } else {
                    if (CONFIG.onlyPreferred) {
                        currentPlayerInfo = PlayerInfo.EMPTY;
                    } else {
                        cyclePlayers();
                    }
                }
            }
        }
    }

    public static void refresh() {
        ConcurrentHashMap<String, PlayerInfo> refreshed = new ConcurrentHashMap<>();
        loadPlayers(refreshed);
        players = refreshed;
    }

    public  static void cyclePlayers() {
        if (players.mappingCount() > 0 && !CONFIG.onlyPreferred) {
            List<String> keys = new ArrayList<>(players.keySet());
            int index = keys.indexOf(currentPlayerInfo.busname);
            currentPlayerInfo = players.get(keys.get(index + 1 == keys.size() ? 0 : index + 1));
        } else {
            currentPlayerInfo = PlayerInfo.EMPTY;
        }
    }

    private static class NameOwnerChangedHandler implements DBusSigHandler<DBus.NameOwnerChanged> {
        @Override
        public void handle(DBus.NameOwnerChanged signal) {
            if (signal.newOwner.isEmpty() && !signal.oldOwner.isEmpty()
                    && players.containsKey(signal.name)) {
                AlbumArtManager.getInstance().remove(players.remove(signal.name).metadata.album_art);
                if (signal.name.equals(currentPlayerInfo.busname)) {
                    if (!CONFIG.onlyPreferred) {
                        if (players.containsKey(CONFIG.preferred)) {
                            currentPlayerInfo = players.get(CONFIG.preferred);
                        } else {
                            cyclePlayers();
                        }
                    } else {
                        currentPlayerInfo = PlayerInfo.EMPTY;
                    }
                }
            } else if (!signal.newOwner.isEmpty() && signal.oldOwner.isEmpty()
                    && signal.name.startsWith(busPrefix)) {
                PlayerInfo player = PlayerInfo.of(signal.name, false);
                players.put(signal.name, player);
                if (signal.name.equals(CONFIG.preferred)) {
                    currentPlayerInfo = player;
                }
                if (currentPlayerInfo.isEmpty() && !CONFIG.onlyPreferred) {
                    cyclePlayers();
                }
            }
        }
    }

    private static class SeekedHandler implements DBusSigHandler<Player.Seeked> {
        public void handle(Player.Seeked signal) {
            for (String busName : players.keySet()) {
                // check if signal came from the current player
                try {
                    if (ConnectionManager.getInstance().owner(busName).equals(signal.getSource())) {
                        PlayerInfo player = players.get(busName).seeked(signal);
                        players.put(busName, player);
                        if (busName.equals(currentPlayerInfo.busname)) {
                            currentPlayerInfo = player;
                        }
                        break;
                    }
                } catch (DBusExecutionException e) {
                }
            }
        }
    }

    private static class PropChangedHandler extends AbstractPropertiesChangedHandler {
        @Override
        public void handle(PropertiesChanged signal) {
            for (String busName : players.keySet()) {
                // check if signal came from the current player
                try {
                    if (ConnectionManager.getInstance().owner(busName).equals(signal.getSource())) {
                        PlayerInfo player = players.get(busName);
                        String art_url = player.metadata.art_url;
                        String trackid = player.metadata.trackid;
                        player = player.propertiesChanged(signal);
                        players.put(busName, player);
                        if (busName.equals(currentPlayerInfo.busname)) {
                            currentPlayerInfo = player;
                        }
                        if (!player.metadata.trackid.equals(trackid)
                                || !player.metadata.art_url.equals(art_url)) {
                            player = AlbumArtManager.getInstance().loadAlbumArt(player);
                            if (players.containsKey(busName)) {
                                if (players.put(busName, player) == currentPlayerInfo) {
                                    currentPlayerInfo = player;
                                }
                            }
                        }
                        break;
                    }
                } catch (DBusExecutionException e) {
                }
            }
        }
    }
}
