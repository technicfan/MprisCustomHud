package io.github.technicfan.mpriscustomhud.source.mpris;

import java.util.List;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.interfaces.Properties;
import org.freedesktop.dbus.interfaces.Properties.PropertiesChanged;
import org.freedesktop.dbus.types.Variant;

import io.github.technicfan.mpriscustomhud.source.Metadata;
import io.github.technicfan.mpriscustomhud.source.PlayerInfo;

public class MprisPlayerInfo implements PlayerInfo {
    public final static MprisPlayerInfo EMPTY = new MprisPlayerInfo();
    private final static long microToMs = 1000L;
    private final long startPosition, startTime;
    private final boolean existing;
    private final Player player;

    public final String name, busname, repeat;
    public final boolean shuffle, playing;
    public final double rate, volume;
    public final MprisMetadata metadata;

    @Override
    public long progress() {
        return Math.min(playing ? currentPosition() : startPosition, metadata.duration);
    }

    public void play() {
        if (player != null) player.Play();
    }

    public void pause() {
        if (player != null) player.Pause();
    }

    public void playpause() {
        if (player != null) player.PlayPause();
    }

    public void next() {
        if (player != null) player.Next();
    }

    public void previous() {
        if (player != null) player.Previous();
    }

    private MprisPlayerInfo(
        String busname,
        String name,
        String repeat,
        boolean shuffle,
        boolean playing,
        boolean existing,
        long startPosition,
        long startTime,
        double rate,
        double volume,
        Player player,
        MprisMetadata metadata
    ) {
        this.busname = busname;
        this.name = name;
        this.repeat = repeat;
        this.shuffle = shuffle;
        this.playing = playing;
        this.existing = existing;
        this.startPosition = startPosition;
        this.startTime = startTime;
        this.rate = rate;
        this.volume = volume;
        this.player = player;
        this.metadata = metadata;
    }

    private MprisPlayerInfo() {
        this("", "", "", false, false, false, 0, 0, 0, 0, null, new MprisMetadata());
    }

    private MprisPlayerInfo(String busname, Player player) {
        this(busname, "", "", false, false, false, 0, 0, 0, 0, player, new MprisMetadata());
    }

    protected static MprisPlayerInfo of(String busname, boolean existing) {
        Player player;
        try {
            player = MprisConnectionManager.getInstance()
                    .get(busname, "/org/mpris/MediaPlayer2", Player.class);
        } catch (DBusException e) {
            player = null;
        }
        if (existing) {
            return new MprisPlayerInfo(busname, player).refresh();
        } else {
            return new MprisPlayerInfo(busname, player);
        }
    }

    private MprisPlayerInfo updateData(Map<String, Variant<?>> data,
            List<String> removed, boolean init) {
        String name = this.name, loop = this.repeat;
        boolean playing = this.playing, shuffle = this.shuffle, existing = true;
        long startPosition = this.startPosition, startTime = this.startTime;
        double rate = this.rate, volume = this.volume;
        MprisMetadata metadata = this.metadata;
        Player player = this.player;
        if (removed != null) {
            for (String property : removed) {
                switch (property) {
                    case "Identity":
                        name = "";
                    case "LoopStatus":
                        loop = "";
                    case "Shuffle":
                        shuffle = false;
                    case "Rate":
                        rate = 1.0;
                    case "Volume":
                        volume = 1.0;
                    case "PlaybackStatus": {
                        playing = false;
                    }
                    case "Metadata": {
                        metadata = new MprisMetadata();
                    }
                }
            }
        }
        if (data.containsKey("Identity")) {
            name = (String) data.get("Identity").getValue();
        }
        if (data.containsKey("LoopStatus")) {
            loop = (String) data.get("LoopStatus").getValue();
        }
        if (data.containsKey("Shuffle")) {
            shuffle = (boolean) data.get("Shuffle").getValue();
        }
        if (data.containsKey("Rate")) {
            startPosition = currentPosition();
            startTime = System.currentTimeMillis();
            rate = (double) data.get("Rate").getValue();
        }
        if (data.containsKey("Volume")) {
            volume = (double) data.get("Volume").getValue();
        }
        if (data.containsKey("PlaybackStatus")) {
            if (!init && data.get("PlaybackStatus").getValue().toString().equals("Stopped")) {
                return new MprisPlayerInfo(busname, player);
            }
            boolean tempPlaying = data.get("PlaybackStatus")
                    .getValue().toString().equals("Playing");
            if (!playing && tempPlaying) {
                startTime = System.currentTimeMillis();
            } else if (playing && !tempPlaying) {
                startPosition = currentPosition();
            }
            playing = tempPlaying;
        }
        if (data.containsKey("Metadata")) {
            Map<?, ?> newMetadata = (Map<?, ?>) data
                    .get("Metadata")
                    .getValue();
            Map<String, Object> metaData = new HashMap<>();
            for (Map.Entry<?, ?> entry : newMetadata.entrySet()) {
                metaData.put((String) entry.getKey(), ((Variant<?>) entry.getValue()).getValue());
            }
            metadata = new MprisMetadata(metaData, metadata.album_art);
        }
        if (init && data.containsKey("Position")) {
            long positionLong = (long) data.get("Position").getValue();
            startTime = System.currentTimeMillis();
            startPosition = positionLong / microToMs;
        } else if (!this.metadata.trackid.equals(metadata.trackid)) {
            // needed as the Seeked signal doesn't have to be
            // emitted when tracks change
            startTime = System.currentTimeMillis();
            startPosition = 0;
        }

        return new MprisPlayerInfo(busname, name, loop, shuffle, playing, existing,
                startPosition, startTime, rate, volume, player, metadata);
    }

    private long currentPosition() {
        return startPosition + (long) ((System.currentTimeMillis() - startTime) * rate);
    }

    private MprisPlayerInfo refresh() {
        try {
            if (Arrays.asList(MprisConnectionManager.getInstance().names()).contains(busname)) {
                Properties properties = MprisConnectionManager.getInstance()
                        .get(busname, "/org/mpris/MediaPlayer2", Properties.class);
                Map<String, Variant<?>> data = properties
                        .GetAll("org.mpris.MediaPlayer2.Player");
                data.putAll(properties.GetAll("org.mpris.MediaPlayer2"));
                return updateData(data, null, true);
            }
        } catch (DBusException e) {
        }
        return new MprisPlayerInfo(busname, player);
    }

    protected MprisPlayerInfo seeked(Player.Seeked signal) {
        return new MprisPlayerInfo(busname, name, repeat, shuffle, playing, existing,
                signal.getPosition() / microToMs, System.currentTimeMillis(),
                rate, volume, player, metadata);
    }

    protected MprisPlayerInfo propertiesChanged(PropertiesChanged signal) {
        if (existing) {
            Map<String, Variant<?>> changed = signal.getPropertiesChanged();
            return updateData(changed, signal.getPropertiesRemoved(), false);
        } else {
            return refresh();
        }
    }

    @Override
    public boolean isEmpty() {
        return this == EMPTY;
    }

    protected MprisPlayerInfo update(MprisAlbumArt newAlbumArt) {
        return new MprisPlayerInfo(busname, name, repeat, shuffle, playing, existing, startPosition,
                startTime, rate, volume, player, new MprisMetadata(metadata, newAlbumArt));
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String id() {
        return busname;
    }

    @Override
    public String repeat() {
        return repeat;
    }

    @Override
    public boolean shuffle() {
        return shuffle;
    }

    @Override
    public boolean playing() {
        return playing;
    }

    @Override
    public double rate() {
        return rate;
    }

    @Override
    public double volume() {
        return volume;
    }

    @Override
    public Metadata metadata() {
        return metadata;
    }
}
