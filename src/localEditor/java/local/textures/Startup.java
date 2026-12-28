package local.textures;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** Finish blocking pack I/O before Minecraft creates its graphics window. */
public final class Startup implements PreLaunchEntrypoint {
    @Override public void onPreLaunch(){
        Updates.prepare(FabricLoader.getInstance().getModContainer("localtexturestudio").orElseThrow());
    }
}
