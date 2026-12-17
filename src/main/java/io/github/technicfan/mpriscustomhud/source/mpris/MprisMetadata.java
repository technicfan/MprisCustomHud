package io.github.technicfan.mpriscustomhud.source.mpris;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;

import org.freedesktop.dbus.DBusPath;
import org.freedesktop.dbus.types.UInt64;

import io.github.technicfan.mpriscustomhud.source.AlbumArt;
import io.github.technicfan.mpriscustomhud.source.Metadata;

public class MprisMetadata implements Metadata {
    public final String track, trackid, album, artist, lyrics,
            created_at, first_played, last_played, art_url, url;
    public final List<String> artists, album_artists,
            comments, composers, genres, lyricists;
    public final int bpm, disc, number, times_played;
    public final float auto_rating, user_rating;
    public final long duration;
    public final MprisAlbumArt album_art;
    private final long creationTime;
    private final static long microToMs = 1000L;

    MprisMetadata() {
        this(Map.of(), MprisAlbumArt.EMPTY);
    }

    MprisMetadata(MprisMetadata metadata, MprisAlbumArt albumArt) {
        this.trackid = metadata.trackid;
        this.duration = metadata.duration;
        this.art_url = metadata.art_url;
        this.album = metadata.album;
        this.album_artists = metadata.album_artists;
        this.artists = metadata.artists;
        this.artist = metadata.artist;
        this.lyrics = metadata.lyrics;
        this.bpm = metadata.bpm;
        this.auto_rating = metadata.auto_rating;
        this.comments = metadata.comments;
        this.composers = metadata.composers;
        this.created_at = metadata.created_at;
        this.disc = metadata.disc;
        this.first_played = metadata.first_played;
        this.genres = metadata.genres;
        this.last_played = metadata.last_played;
        this.lyricists = metadata.lyricists;
        this.track = metadata.track;
        this.number = metadata.number;
        this.url = metadata.url;
        this.times_played = metadata.times_played;
        this.user_rating = metadata.user_rating;
        this.creationTime = metadata.creationTime;
        this.album_art = albumArt;
    }

    MprisMetadata(Map<String, ?> metadata, MprisAlbumArt oldAlbumArt) {
        this.trackid = getString(metadata.get("mpris:trackid"));
        Object length = metadata.get("mpris:length");
        if (length != null) {
            if (length instanceof UInt64) {
                this.duration = ((UInt64) length).value()
                        .divide(BigInteger.valueOf(microToMs)).longValue();
            } else {
                this.duration = (long) length / microToMs;
            }
        } else {
            this.duration = 0;
        }
        this.art_url = getString(metadata.get("mpris:artUrl"));
        this.album = getString(metadata.get("xesam:album"));
        this.album_artists = getList(metadata.get("xesam:albumArtist"));
        this.artists = getList(metadata.get("xesam:artist"));
        this.artist = this.artists.size() > 0 ? this.artists.get(0) : "";
        this.lyrics = getString(metadata.get("xesam:asText"));
        this.bpm = getNumber(metadata.get("xesam:audioBPM")).intValue();
        this.auto_rating = getNumber(metadata.get("xesam:autoRating")).floatValue();
        this.comments = getList(metadata.get("xesam:comment"));
        this.composers = getList(metadata.get("xesam:composer"));
        this.created_at = getString(metadata.get("xesam:contentCreated"));
        this.disc = getNumber(metadata.get("xesam:discNumber")).intValue();
        this.first_played = getString(metadata.get("xesam:firstUsed"));
        this.genres = getList(metadata.get("xesam:genre"));
        this.last_played = getString(metadata.get("xesam:lastUsed"));
        this.lyricists = getList(metadata.get("xesam:lyricist"));
        this.track = getString(metadata.get("xesam:title"));
        this.number = getNumber(metadata.get("xesam:trackNumber")).intValue();
        this.url = getString(metadata.get("xesam:url"));
        this.times_played = getNumber(metadata.get("xesam:useCount")).intValue();
        this.user_rating = getNumber(metadata.get("xesam:userRating")).floatValue();
        this.creationTime = System.currentTimeMillis();
        this.album_art = oldAlbumArt;
    }

    private static String getString(Object obj) {
        if (obj == null) return "";
        if (obj instanceof String string) {
            return string;
        // mpris:trackid should be a DBusPath
        // it's right there in the docs lol
        } else if (obj instanceof DBusPath path) {
            return path.getPath();
        } else {
            return "";
        }
    }

    private static Number getNumber(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number number) {
            return number;
        } else {
            return 0;
        }
    }

    private static List<String> getList(Object obj) {
        if (obj == null) return List.of();
        if (obj instanceof List<?> tempList) {
            String[] list = new String[tempList.size()];
            for (int i = 0; i < tempList.size(); i++) {
                list[i] = (String) tempList.get(i);
            }
            return List.of(list);
        } else {
            return List.of();
        }
    }

    @Override
    public String track() {
        return track;
    }

    @Override
    public String trackid() {
        return trackid;
    }

    @Override
    public String album() {
        return album;
    }

    @Override
    public String artist() {
        return artist;
    }

    @Override
    public String lyrics() {
        return lyrics;
    }

    @Override
    public String created_at() {
        return created_at;
    }

    @Override
    public String first_played() {
        return first_played;
    }

    @Override
    public String last_played() {
        return last_played;
    }

    @Override
    public String art_url() {
        return art_url;
    }

    @Override
    public String url() {
        return url;
    }

    @Override
    public List<String> artists() {
        return artists;
    }

    @Override
    public List<String> album_artists() {
        return album_artists;
    }

    @Override
    public List<String> comments() {
        return comments;
    }

    @Override
    public List<String> composers() {
        return composers;
    }

    @Override
    public List<String> genres() {
        return genres;
    }

    @Override
    public List<String> lyricists() {
        return lyricists;
    }

    @Override
    public int bpm() {
        return bpm;
    }

    @Override
    public int disc() {
        return disc;
    }

    @Override
    public int number() {
        return number;
    }

    @Override
    public int times_played() {
        return times_played;
    }

    @Override
    public float auto_rating() {
        return auto_rating;
    }

    @Override
    public float user_rating() {
        return user_rating;
    }

    @Override
    public long duration() {
        return duration;
    }

    @Override
    public long data_age() {
        return System.currentTimeMillis() - creationTime;
    }

    @Override
    public AlbumArt album_art() {
        return album_art;
    }
}
