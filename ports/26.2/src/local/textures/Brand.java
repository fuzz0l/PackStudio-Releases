package local.textures;

import java.awt.Color;
import net.minecraft.*;

final class Brand {
    private static final net.minecraft.resources.Identifier original=StudioGui.id("textures/gui/logo_mark.png");
    private static final net.minecraft.resources.Identifier shade=StudioGui.id("runtime/brand");
    private static final net.minecraft.resources.Identifier light=StudioGui.id("runtime/brand_light");
    private static boolean ready;
    private static boolean prepare(){
        if(ready)return true;
        try(var stream=Brand.class.getResourceAsStream("/assets/localtexturestudio/textures/gui/logo_mark.png");
            var src=com.mojang.blaze3d.platform.NativeImage.read(stream)){
            int w=src.getWidth(),h=src.getHeight();
            var mask=new com.mojang.blaze3d.platform.NativeImage(w,h,false);
            var highlights=new com.mojang.blaze3d.platform.NativeImage(w,h,false);
            for(int x=0;x<w;x++)for(int y=0;y<h;y++){
                int c=src.getPixel(x,y);
                int a=c>>>24;
                int value=Math.min(255,(int)((c>>16&255)*.54+(c>>8&255)*.72));
                int gloss=Math.max(0,(c>>8&255)-135)*a/170;
                mask.setPixel(x,y,(a<<24)|(value*0x010101));
                highlights.setPixel(x,y,(gloss<<24)|0xffffff);
            }
            var manager=net.minecraft.client.Minecraft.getInstance().getTextureManager();
            manager.register(shade,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",mask));
            manager.register(light,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",highlights));
            ready=true;
        }catch(java.io.IOException e){return false;}
        return true;
    }
    static void draw(net.minecraft.client.gui.GuiGraphicsExtractor g,int accent){
        if(accent==0xffff922b||!prepare()){
            StudioGui.picture(g,original,123,41,72,76,710,744);
            return;
        }
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,shade,123,41,0,0,72,76,710,744,710,744,accent);
        StudioGui.picture(g,light,123,41,72,76,710,744);
    }
}
