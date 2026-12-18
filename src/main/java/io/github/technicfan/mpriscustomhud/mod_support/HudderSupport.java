package io.github.technicfan.mpriscustomhud.mod_support;

//? if >=1.21.1 {
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
//? if >=1.21.2 <=26.3 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
//? if >26.3
/*import net.minecraft.client.gui.GuiPipeline;*/
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.11 {
/*
import dev.ngspace.hudder.api.functionsandconsumers.FunctionAndConsumerAPI;
import dev.ngspace.hudder.api.variableregistry.DataVariableRegistry;
import dev.ngspace.hudder.api.variableregistry.DataVariable;
import dev.ngspace.hudder.api.variableregistry.VariableTypes;
import dev.ngspace.hudder.main.HudderRenderer;
import dev.ngspace.hudder.uielements.AUIElement;
*/
//?} else {
import io.github.ngspace.hudder.main.HudderRenderer;
import io.github.ngspace.hudder.uielements.AUIElement;
import io.github.ngspace.hudder.compilers.utils.functionandconsumerapi.FunctionAndConsumerAPI;
//? if >=1.21.9 {
import io.github.ngspace.hudder.data_management.api.DataVariableRegistry;
import io.github.ngspace.hudder.data_management.api.DataVariable;
import io.github.ngspace.hudder.data_management.api.VariableTypes;
//?} else {
/*import io.github.ngspace.hudder.data_management.ObjectDataAPI;*/
//?}
//?}

import io.github.technicfan.mpriscustomhud.MprisCustomHud;
import io.github.technicfan.mpriscustomhud.source.AlbumArt;
//?}

public class HudderSupport {
    //? if >=1.21.1 {
    //? if >=1.21.9 && <26.2 {
    private static VariableTypes.Type<?>[] types = new VariableTypes.Type<?>[]{
        VariableTypes.STRING, VariableTypes.BOOLEAN,
        VariableTypes.NUMBER, VariableTypes.OBJECT
    };
    //?} else if <1.21.9 {
    /*@FunctionalInterface
    private interface DataVariable<T> {
        public T get(String k);
    }*/
    //?}


    /*? if >26.1 {*//*@SuppressWarnings("unchecked")*//*?}*/
    private static <T> void registerVariable(DataVariable<T> variable, int type, String name) {
        //? if >26.1 {
        /*switch (type) {
            case 0: {
                DataVariableRegistry.registerStringVariable((DataVariable<String>) variable, name);
                break;
            }
            case 1: {
                DataVariableRegistry
                        .registerBooleanVariable((DataVariable<Boolean>) variable, name);
                break;
            }
            case 2: {
                DataVariableRegistry.registerNumberVariable((DataVariable<Number>) variable, name);
                break;
            }
            case 3: {
                DataVariableRegistry.registerObjectVariable((DataVariable<Object>) variable, name);
            }
        }*/
        //?} else if >=1.21.9 {
        DataVariableRegistry.registerVariable(variable, types[type], name);
        //?} else {
        /*ObjectDataAPI.addObjectGetter(k -> k.equals(name) ? variable.get(k) : null);*/
        //?}
    }
    //?}

    public static String register() {
        //? if >=1.21.1 {
        registerVariable(k -> true, 1, "has_mpris");
        registerVariable(k -> MprisCustomHud.getPlayerManager().getCurrentPlayerInfo().isEmpty()
                ? null : MprisCustomHud.getPlayerManager().getCurrentPlayerInfo(), 3, "mpris_player");
        registerVariable(k -> MprisCustomHud.getPlayerManager().getPlayers(), 3, "mpris_players");

        ModSupport.STRINGS.forEach((v, f) -> {
            registerVariable(k -> ModSupport.nullIfEmpty(f)
                    .apply(MprisCustomHud.getPlayerManager().getCurrentPlayerInfo()), 0, "mpris_" + v);
        });

        ModSupport.BOOLEANS.forEach((v, f) -> {
            registerVariable(k -> f.apply(MprisCustomHud.getPlayerManager().getCurrentPlayerInfo()), 1, "mpris_" + v);
        });

        ModSupport.NUMBERS.forEach((v, f) -> {
            registerVariable(k -> f.apply(MprisCustomHud.getPlayerManager().getCurrentPlayerInfo()), 2, "mpris_" + v);
        });

        ModSupport.TIMES.forEach((v, f) -> {
            registerVariable(k -> f.apply(MprisCustomHud.getPlayerManager().getCurrentPlayerInfo()), 2, "mpris_" + v);
        });

        ModSupport.LISTS.forEach((v, f) -> {
            registerVariable(k -> f.get(), 3, v);
        });

        FunctionAndConsumerAPI.getInstance()
            //? if <26.2 {
            .registerConsumer((ui, c, args) -> {
            //?} else
            /*.registerPositionedConsumer((ui, c, pos, conf, args) -> {*/
            AlbumArt albumArt;
            Object id = args[0].asType(Object.class);
            if (id instanceof AlbumArt art) {
                albumArt = art;
            } else if (id instanceof String name) {
                albumArt = MprisCustomHud.getPlayerManager().getPlayerInfoOrEmpty(name).metadata().album_art();
            } else {
                //? if <26.2 {
                throw new IllegalArgumentException(
                        "First argument has to be either String or AlbumArt");
                //?} else {
                /*throw new dev.ngspace.hudder.exceptions.ExecutionException(
                          "First argument has to be either String or AlbumArt", pos);*/
                //?}
            }
            ui.addUIElement(new AlbumArtElement(albumArt, args[1].asInt(),
                    args[2].asInt(), args[3].asInt(), args[4].asInt()));
        }, "mpris_album_art");

        FunctionAndConsumerAPI.getInstance()
            //? if <26.2 {
            .registerFunction((ui, c, args) -> { 
            //?} else
            /*.registerPositionedFunction((ui, c, pos, conf, args) -> {*/
            return MprisCustomHud.getPlayerManager().getPlayerInfo(args[0].asString());
        }, "mpris_player");

        return "Registered Hudder variables and functions";
        //?} else {
        /* return null; */
        //?}
    }

    //? if >=1.21.1 {
    private static class AlbumArtElement extends AUIElement {
        public final int x;
        public final int y;
        public final int width;
        public final int height;
        public final ResourceLocation id;

        public AlbumArtElement(AlbumArt albumArt, int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            if (width == 0 && height == 0) {
                this.height = albumArt.height();
                this.width = albumArt.width();
            } else if (width == 0) {
                this.height = height;
                this.width = (int) (height * albumArt.width() / albumArt.height());
            } else if (height == 0) {
                this.width = width;
                this.height = (int) (width * albumArt.height() / albumArt.width());
            } else {
                this.height = height;
                this.width = width;
            }
            this.id = albumArt.id();
        }

        @Override
        public void renderElement(GuiGraphics context,
                HudderRenderer renderer, DeltaTracker delta) {
            //? if >=1.21.6 {
            context.blit(RenderPipelines.GUI_TEXTURED,
                    id, x, y, 0, 0, width, height, width, height);
            //?} else if >=1.21.2 {
            /*context.blit(net.minecraft.client.renderer.RenderType::guiTexturedOverlay,
                   id, x, y, 0, 0, width, height, width, height);*/
            //?} else
            /*context.blit(id, x, y, 0, 0, width, height, width, height);*/
        }
    }
    //?}
}
