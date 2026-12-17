package io.github.technicfan.mpriscustomhud.source.mpris;

import io.github.technicfan.mpriscustomhud.MprisCustomHud;
import io.github.technicfan.mpriscustomhud.source.AlbumArt;
import net.minecraft.resources.ResourceLocation;

public class MprisAlbumArt implements AlbumArt {
    public static final MprisAlbumArt EMPTY = new MprisAlbumArt(
            MprisCustomHud.getId("textures/missing.png"), 0, 256, 256);
    private final ResourceLocation id;
    public final int width;
    public final int height;
    public final int color;

    public MprisAlbumArt(ResourceLocation id, int color, int width, int height) {
        this.id = id;
        this.color = color;
        this.width = width;
        this.height = height;
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public int color() {
        return color;
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public boolean exists() {
        return this != EMPTY;
    }
}
