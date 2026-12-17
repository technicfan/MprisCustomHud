package io.github.technicfan.mpriscustomhud.source;

import net.minecraft.resources.ResourceLocation;

public interface AlbumArt {
    public ResourceLocation id();
    public int color();
    public int width();
    public int height();
    public boolean exists();
}
