package io.github.technicfan.mpriscustomhud.source;

import java.util.List;

public interface Metadata {
    public String track();
    public String trackid();
    public String album();
    public String artist();
    public String lyrics();
    public String created_at();
    public String first_played();
    public String last_played();
    public String art_url();
    public String url();
    public List<String> artists();
    public List<String> album_artists();
    public List<String> comments();
    public List<String> composers();
    public List<String> genres();
    public List<String> lyricists();
    public int bpm();
    public int disc();
    public int number();
    public int times_played();
    public float auto_rating();
    public float user_rating();
    public long duration();
    public long data_age();
    public AlbumArt album_art();
}
