package io.github.technicfan.mpriscustomhud.mpris;

import net.minecraft.resources.ResourceLocation;

public class AlbumArt {
    public static final AlbumArt EMPTY = new AlbumArt(
            ResourceLocation.fromNamespaceAndPath("MOD_ID",
            "textures/missing.png"), 0, 256, 256);
    private final ResourceLocation id;
    public final int width;
    public final int height;
    public final int color;

    public AlbumArt(ResourceLocation id, int color, int width, int height) {
        this.id = id;
        this.color = color;
        this.width = width;
        this.height = height;
    }

    public ResourceLocation getId() {
        return id;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean exists() {
        return this != EMPTY;
    }
}
