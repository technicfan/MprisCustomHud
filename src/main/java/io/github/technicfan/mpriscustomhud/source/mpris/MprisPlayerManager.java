package io.github.technicfan.mpriscustomhud.source.mpris;

import java.net.ConnectException;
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
import io.github.technicfan.mpriscustomhud.source.PlayerInfo;
import io.github.technicfan.mpriscustomhud.source.PlayerManager;

public class MprisPlayerManager implements PlayerManager {
    private static final String busPrefix = "org.mpris.MediaPlayer2.";

    private ConcurrentHashMap<String, MprisPlayerInfo> players = new ConcurrentHashMap<>();
    private MprisPlayerInfo currentPlayerInfo = MprisPlayerInfo.EMPTY;
    private Config CONFIG;
    private boolean hasBeenSetup = false;

    @Override
    public void setup(Config config) throws ConnectException {
        if (!hasBeenSetup) {
            CONFIG = config;
            try {
                if (!MprisConnectionManager.getInstance().isConnected()) {
                    MprisConnectionManager.getInstance().connect();
                }
            } catch (DBusException e) {
                throw new ConnectException(e.getMessage());
            }
            loadPlayers(players);
            try {
                // listen for name owner changes to reset the values in case the player
                // terminates
                MprisConnectionManager.getInstance().addSigHandler(NameOwnerChanged.class, new NameOwnerChangedHandler());
                // listen for music Properties changess (like metadata, shuffle status, ...)
                MprisConnectionManager.getInstance().addSigHandler(PropertiesChanged.class, new PropChangedHandler());
                // listen for progress jumps
                MprisConnectionManager.getInstance().addSigHandler(Player.Seeked.class, new SeekedHandler());
            } catch (DBusException e) {
                throw new ConnectException(e.getMessage());
            }
            hasBeenSetup = true;
        }
    }

    private void loadPlayers(ConcurrentHashMap<String, MprisPlayerInfo> players) {
        for (String name : MprisConnectionManager.getInstance().names()) {
            if (name.startsWith(busPrefix)) {
                MprisPlayerInfo player = MprisPlayerInfo.of(name, true);
                if (name.equals(CONFIG.preferred)
                        || (currentPlayerInfo.isEmpty() && !CONFIG.onlyPreferred)) {
                    currentPlayerInfo = player;
                }
                players.put(name, player);
                CompletableFuture.runAsync(() -> {
                    MprisPlayerInfo updatedPlayer = AlbumArtManager.getInstance().loadAlbumArt(player);
                    players.put(name, updatedPlayer);
                    if (player == currentPlayerInfo) {
                        currentPlayerInfo = updatedPlayer;
                    }
                });
            }
        }
    }

    @Override
    public PlayerInfo getPlayerInfo(String name) {
        return players.get(name.length() > 23 ? name : busPrefix + name);
    }

    @Override
    public PlayerInfo getPlayerInfoOrEmpty(String name) {
        return players.getOrDefault(name.length() > 23 ? name : busPrefix + name, MprisPlayerInfo.EMPTY);
    }

    @Override
    public PlayerInfo getCurrentPlayerInfo() {
        return currentPlayerInfo;
    }

    @Override
    public List<String> getAvailablePlayers() {
        return players.keySet().stream().map(s -> s.substring(23)).toList();
    }

    @Override
    public List<? extends PlayerInfo> getPlayers() {
        return players.values().stream().toList();
    }

    @Override
    public String getCurrentPlayerName() {
        return currentPlayerInfo.isEmpty() ? "None" : currentPlayerInfo.name();
    }

    private Player getPlayer() {
        if (!currentPlayerInfo.isEmpty()) {
            try {
                return MprisConnectionManager.getInstance()
                            .get(currentPlayerInfo.id(), "/org/mpris/MediaPlayer2", Player.class);
            } catch (DBusException e) {
            }
        }
        return null;
    }
    
    @Override
    public void play() {
        Player player = getPlayer();
        if (player != null) {
            player.Play();
        }
    }

    @Override
    public void pause() {
        Player player = getPlayer();
        if (player != null) {
            player.Pause();
        }
    }

    @Override
    public void playPause() {
        Player player = getPlayer();
        if (player != null) {
            player.PlayPause();
        }
    }

    @Override
    public void next() {
        Player player = getPlayer();
        if (player != null) {
            player.Next();
        }       
    }

    @Override
    public void previous() {
        Player player = getPlayer();
        if (player != null) {
            player.Previous();
        }       
    }

    @Override
    public void setPreferred(String preferred) {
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
                    currentPlayerInfo = MprisPlayerInfo.EMPTY;
                }
            }
        }
    }

    @Override
    public void setOnlyPreferred(boolean onlyPreferred) {
        if (CONFIG.onlyPreferred != onlyPreferred) {
            CONFIG = CONFIG.setOnlyPreferred(onlyPreferred);
            if (!CONFIG.preferred.equals(currentPlayerInfo.id())) {
                if (players.containsKey(CONFIG.preferred)) {
                    currentPlayerInfo = players.get(CONFIG.preferred);
                } else {
                    if (CONFIG.onlyPreferred) {
                        currentPlayerInfo = MprisPlayerInfo.EMPTY;
                    } else {
                        cyclePlayers();
                    }
                }
            }
        }
    }

    @Override
    public void refresh() {
        ConcurrentHashMap<String, MprisPlayerInfo> refreshed = new ConcurrentHashMap<>();
        loadPlayers(refreshed);
        players = refreshed;
    }

    @Override
    public void cyclePlayers() {
        if (players.mappingCount() > 0 && !CONFIG.onlyPreferred) {
            List<String> keys = new ArrayList<>(players.keySet());
            int index = keys.indexOf(currentPlayerInfo.id());
            currentPlayerInfo = players.get(keys.get(index + 1 == keys.size() ? 0 : index + 1));
        } else {
            currentPlayerInfo = MprisPlayerInfo.EMPTY;
        }
    }

    private class NameOwnerChangedHandler implements DBusSigHandler<DBus.NameOwnerChanged> {
        @Override
        public void handle(DBus.NameOwnerChanged signal) {
            if (signal.newOwner.isEmpty() && !signal.oldOwner.isEmpty()
                    && players.containsKey(signal.name)) {
                AlbumArtManager.getInstance().remove(players.remove(signal.name).metadata().album_art());
                if (signal.name.equals(currentPlayerInfo.id())) {
                    if (!CONFIG.onlyPreferred) {
                        if (players.containsKey(CONFIG.preferred)) {
                            currentPlayerInfo = players.get(CONFIG.preferred);
                        } else {
                            cyclePlayers();
                        }
                    } else {
                        currentPlayerInfo = MprisPlayerInfo.EMPTY;
                    }
                }
            } else if (!signal.newOwner.isEmpty() && signal.oldOwner.isEmpty()
                    && signal.name.startsWith(busPrefix)) {
                MprisPlayerInfo player = MprisPlayerInfo.of(signal.name, false);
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

    private class SeekedHandler implements DBusSigHandler<Player.Seeked> {
        public void handle(Player.Seeked signal) {
            for (String busName : players.keySet()) {
                // check if signal came from the current player
                try {
                    if (MprisConnectionManager.getInstance().owner(busName).equals(signal.getSource())) {
                        MprisPlayerInfo player = players.get(busName).seeked(signal);
                        players.put(busName, player);
                        if (busName.equals(currentPlayerInfo.id())) {
                            currentPlayerInfo = player;
                        }
                        break;
                    }
                } catch (DBusExecutionException e) {
                }
            }
        }
    }

    private class PropChangedHandler extends AbstractPropertiesChangedHandler {
        @Override
        public void handle(PropertiesChanged signal) {
            for (String busName : players.keySet()) {
                // check if signal came from the current player
                try {
                    if (MprisConnectionManager.getInstance().owner(busName).equals(signal.getSource())) {
                        MprisPlayerInfo player = players.get(busName);
                        String art_url = player.metadata().art_url();
                        String trackid = player.metadata().trackid();
                        player = player.propertiesChanged(signal);
                        players.put(busName, player);
                        if (busName.equals(currentPlayerInfo.id())) {
                            currentPlayerInfo = player;
                        }
                        if (!player.metadata().trackid().equals(trackid)
                                || !player.metadata().art_url().equals(art_url)) {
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
