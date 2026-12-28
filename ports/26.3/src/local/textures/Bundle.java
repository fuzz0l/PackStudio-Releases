package local.textures;

import java.io.*;
import java.nio.file.*;
import java.lang.reflect.Proxy;
import java.util.*;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.fabric.api.resource.*;
import net.minecraft.network.chat.Component;

final class Bundle {
    private static Path core;
    static boolean embedded(String path){
        return path.contains("/totem/glitchcore/")||path.contains("/totem/indications/");
    }
    static InputStream open(String path) throws IOException {
        return core==null||embedded(path)?Bundle.class.getResourceAsStream(path):Files.newInputStream(core.resolve(path.substring(1)));
    }
    static boolean exists(String path){
        return core==null||embedded(path)?Bundle.class.getResource(path)!=null:Files.isRegularFile(core.resolve(path.substring(1)));
    }
    static ModContainer mount(ModContainer mod,Path file)throws IOException{
        Path root=FileSystems.newFileSystem(file).getPath("/");
        core=root.resolve("resourcepacks/packstudio_core");
        ModContainer packs=(ModContainer)Proxy.newProxyInstance(ModContainer.class.getClassLoader(),
            new Class<?>[]{ModContainer.class},(proxy,method,args)->switch(method.getName()){
                case "getRootPaths"->List.of(root);
                case "getRootPath"->root;
                case "findPath"->Optional.of(root.resolve((String)args[0])).filter(Files::exists);
                default->method.invoke(mod,args);
            });
        if(!ResourceManagerHelper.registerBuiltinResourcePack(StudioGui.id("packstudio_core"),packs,
            net.minecraft.network.chat.Component.literal("Re-PackStudio · Ресурсы"),ResourcePackActivationType.ALWAYS_ENABLED))
            throw new IOException("PackStudio core pack unavailable");
        return packs;
    }
}
