package io.github.technicfan.mpriscustomhud.source;

public interface PlayerInfo {
    public String name();
    public String id();
    public String repeat();
    public boolean shuffle();
    public boolean playing();
    public double rate();
    public double volume();
    public Metadata metadata();
    public long progress();
    public boolean isEmpty();
}
