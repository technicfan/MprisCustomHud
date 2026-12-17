package io.github.technicfan.mpriscustomhud.source;

import java.net.ConnectException;
import java.util.List;

import io.github.technicfan.mpriscustomhud.config.Config;

public interface PlayerManager {
    public void setup(Config config) throws ConnectException;
    // Nullable
    public PlayerInfo getPlayerInfo(String name);
    // != null
    public PlayerInfo getPlayerInfoOrEmpty(String name);
    // != null
    public PlayerInfo getCurrentPlayerInfo();
    public List<String> getAvailablePlayers();
    public List<? extends PlayerInfo> getPlayers();
    public String getCurrentPlayerName();
    public void setPreferred(String preferred);
    public void setOnlyPreferred(boolean onlyPreferred);
    public void refresh();
    public void cyclePlayers();
    public void play();
    public void pause();
    public void playPause();
    public void next();
    public void previous();
}
