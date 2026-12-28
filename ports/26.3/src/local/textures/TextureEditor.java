package local.textures;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;

public final class TextureEditor implements ClientModInitializer {
    static net.minecraft.client.KeyMapping shortcut; private boolean previewed;private int frames;
    @Override public void onInitializeClient() {
        var self=FabricLoader.getInstance().getModContainer("localtexturestudio").orElseThrow();
        var bundle=Updates.start(self);
        if(bundle==null)return;
        try{self=Bundle.mount(self,bundle);}catch(IOException e){throw new UncheckedIOException(e);}
        try(var in=new BufferedReader(new InputStreamReader(TextureEditor.class.getResourceAsStream("/builtin-packs.tsv"),StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                if(line.isBlank())continue;
                String[] row=line.split("\t",2);
                ResourceManagerHelper.registerBuiltinResourcePack(StudioGui.id(row[0]),self,
                    net.minecraft.network.chat.Component.literal("MawGram · "+row[1]),ResourcePackActivationType.NORMAL);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        shortcut = KeyMappingHelper.registerKeyMapping(new net.minecraft.client.KeyMapping(
                "key.localtexturestudio.open", com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD,345,net.minecraft.client.KeyMapping.Category.register(StudioGui.id("main"))));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TextureScreen) return;
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, event) -> {
                if (shortcut.matches(event) && client.gui.screen() == current) {
                    client.gui.setScreen(new TextureScreen(current));
                }
            });
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if(client.gui.screen() instanceof TextureScreen screen){
                screen.saveGuiState();
                LiveTextures.saveState();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            LiveTextures.tick(client);
            if(Boolean.getBoolean("packstudio.portTest") && client.gui.screen() instanceof TextureScreen editor){
                if(++frames%6==0){
                    if(frames==6){editor.checkCategory(0);return;}
                    if(frames==12){editor.checkMouse();return;}
                    int index=frames/6-3;
                    if(index==Catalog.items.length){System.out.println("PORT CHECK PASS");client.stop();return;}
                    if(index<Catalog.items.length)editor.checkCategory(index);
                }
            }
            if (!previewed && Boolean.getBoolean("packstudio.preview") && client.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen && client.gui.overlay()==null) {
                previewed=true;
                var screen = new TextureScreen(client.gui.screen());
                client.gui.setScreen(screen);
            }
            while (shortcut.consumeClick()) {
                if (!(client.gui.screen() instanceof TextureScreen)) client.gui.setScreen(new TextureScreen(client.gui.screen()));
            }
        });
    }
}





