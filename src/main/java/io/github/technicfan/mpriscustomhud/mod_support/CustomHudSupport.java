package io.github.technicfan.mpriscustomhud.mod_support;

import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

//? if <=1.21.11 {
import com.minenash.customhud.HudElements.icon.IconElement;
import com.minenash.customhud.HudElements.interfaces.HudElement;
import com.minenash.customhud.data.Flags;
import com.minenash.customhud.registry.CustomHudRegistry;
import com.minenash.customhud.render.RenderPiece;
import com.minenash.customhud.HudElements.FuncElements.Bool;
import com.minenash.customhud.HudElements.FuncElements.Num;
import com.minenash.customhud.HudElements.FuncElements.Str;

import net.minecraft.client.gui.GuiGraphics;
//? if >=1.21.2 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
import net.minecraft.resources.ResourceLocation;
import io.github.technicfan.mpriscustomhud.MprisCustomHud;
import io.github.technicfan.mpriscustomhud.source.AlbumArt;
//?}
import io.github.technicfan.mpriscustomhud.source.PlayerInfo;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CustomHudSupport {
    //? if <=1.21.11 {
    private static HudElement format(Supplier sup, Function<PlayerInfo, Number> s, Flags f) {
        if (f.formatted) {
            return new Str<PlayerInfo>(sup, p -> formatMicro(s.apply(p)));
        } else {
            return new Num(sup, s, f);
        }
    }

    private static String formatMicro(Number ms) {
        long sec = ms.longValue() / 1000;
        return String.format("%s%02d:%02d", sec / 3600 > 0
                ? String.format("%02d:", sec / 3600) : "", sec / 60 % 60, sec % 60);
    }

    private static HudElement getPlayerAttribute(UUID pid,
            Supplier<PlayerInfo> sup, String name, Flags flags) {
        if (name != null) {
            if (name.equals("album_art")) return new AlbumArtElement(pid, sup, flags);
            if (ModSupport.TIMES.containsKey(name)) {
                return format(sup, ModSupport.TIMES.get(name), flags);
            } else if (ModSupport.BOOLEANS.containsKey(name)) {
                return Flags.wrap(new Bool(sup, ModSupport.BOOLEANS.get(name)), flags);
            } else if (ModSupport.NUMBERS.containsKey(name)) {
                return new Num(sup, ModSupport.NUMBERS.get(name), flags);
            } else if (ModSupport.STRINGS.containsKey(name)) {
                return Flags.wrap(new Str(sup,
                        ModSupport.nullIfEmpty(ModSupport.STRINGS.get(name))), flags);
            }
        }
        return null;
    }
    //?}

    public static String register() {
        //? if <=1.21.11 {
        CustomHudRegistry.registerList("mpris_players", "p", MprisCustomHud.getPlayerManager()::getPlayers,
                (pid, sup, name, flags, context) -> getPlayerAttribute(pid, sup, name, flags));
        CustomHudRegistry.registerParser("mpris_player", (v, c) -> {
            String[] parts = v.split(" ")[0].split(":");
            if (!parts[0].startsWith("mpris_players") && parts[0].startsWith("mpris_")) {
                parts[0] = parts[0].substring(6);
                Flags f = Flags.parse(c.profile().name, c.line(), v.split(" "));
                if (parts.length <= 2 || !parts[0].equals("player")) {
                    return getPlayerAttribute(null, MprisCustomHud.getPlayerManager()::getCurrentPlayerInfo,
                            parts.length == 2 ? parts[1] : parts[0].equals("player")
                            ? null : parts[0], f);
                } else {
                    return getPlayerAttribute(null,
                            () -> MprisCustomHud.getPlayerManager().getPlayerInfoOrEmpty(parts[1]), parts[2], f);
                }
            } else {
                return null;
            }
        });

        ModSupport.LISTS.forEach((v, f) -> {
            CustomHudRegistry.registerList(v, v.substring(7, 10), () -> f.get(),
                    (pid, sup, name, flags, context) -> Flags.wrap(new Str(sup, s -> s), flags));
        });

        return "Registered CustomHud variables";
        //?} else {
        /* return null; */
        //?}
    }

    //? if <=1.21.11 {
    private static class AlbumArtElement extends IconElement {
        private final boolean formatted;
        private final int drawWidth;
        private final Supplier<PlayerInfo> sup;

        private AlbumArtElement(UUID pid, Supplier<PlayerInfo> sup, Flags flags) {
            super(flags, 10);
            this.formatted = flags.formatted;
            this.sup = sup;
            this.drawWidth = (int) (9 * scale);
            this.providerID = pid;
        }

        @Override
        public void render(GuiGraphics context, RenderPiece piece) {
            AlbumArt albumArt = piece.value != null
                    ? ((PlayerInfo) piece.value).metadata().album_art() : sup.get() != null
                    ? sup.get().metadata().album_art() : null;
            if (albumArt == null) {
                return;
            }
            ResourceLocation id = albumArt.id();
            int height = formatted
                    ? (int) (drawWidth * albumArt.height() / albumArt.width()) : drawWidth;
            float y = piece.y;
            if (!referenceCorner)
                y -= (drawWidth-9)/2;

            //? if >=1.21.6 {
            context.pose().pushMatrix();
            rotate(context.pose(), drawWidth, height);
            context.pose().translate(piece.x + shiftX + 0.6f, y + shiftY - 1);
            context.blit(RenderPipelines.GUI_TEXTURED,
                    id, 0, 0, 0, 0, drawWidth, height, drawWidth, height);
            context.pose().popMatrix();
            //?} else {
            /*com.mojang.blaze3d.vertex.PoseStack matrices = context.pose();
            matrices.pushPose();
            matrices.translate(piece.x + shiftX + 0.6f, y + shiftY - 1, 0);
            rotate(matrices, drawWidth, height);
            //? if >=1.21.2 {
            context.blit(net.minecraft.client.renderer.RenderType::guiTexturedOverlay,
                    id, 0, 0, 0, 0, drawWidth, height, drawWidth, height);
            //?} else
            context.blit(id, 0, 0, 0, 0, drawWidth, height, drawWidth, height);
            matrices.popPose();*/
            //?}
        }
    }
    //?}
}
