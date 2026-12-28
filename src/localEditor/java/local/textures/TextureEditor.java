package local.textures;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.class_304;

public final class TextureEditor implements ClientModInitializer {
    static class_304 shortcut; private boolean previewed;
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
                    net.minecraft.class_2561.method_43470("MawGram · "+row[1]),ResourcePackActivationType.NORMAL);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        shortcut = KeyBindingHelper.registerKeyBinding(new class_304(
                "key.localtexturestudio.open", 345, "key.category.localtexturestudio"));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TextureScreen) return;
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, key, scan, modifiers) -> {
                if (shortcut.method_1417(key, scan) && client.field_1755 == current) {
                    client.method_1507(new TextureScreen(current));
                }
            });
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if(client.field_1755 instanceof TextureScreen screen){
                screen.saveGuiState();
                LiveTextures.saveState();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            LiveTextures.tick(client);
            if (!previewed && Boolean.getBoolean("packstudio.preview") && client.field_1755 instanceof net.minecraft.class_442 && client.method_18506()==null) {
                previewed=true;
                var screen = new TextureScreen(client.field_1755);
                client.method_1507(screen);
            }
            while (shortcut.method_1436()) {
                if (!(client.field_1755 instanceof TextureScreen)) client.method_1507(new TextureScreen(client.field_1755));
            }
        });
    }
}





