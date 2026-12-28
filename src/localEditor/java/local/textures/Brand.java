package local.textures;

import java.awt.Color;
import net.minecraft.*;

final class Brand {
    private static final class_2960 original=StudioGui.id("textures/gui/logo_mark.png");
    private static final class_2960 shade=StudioGui.id("runtime/brand");
    private static final class_2960 light=StudioGui.id("runtime/brand_light");
    private static boolean ready;
    private static boolean prepare(){
        if(ready)return true;
        try(var stream=Brand.class.getResourceAsStream("/assets/localtexturestudio/textures/gui/logo_mark.png");
            var src=class_1011.method_4309(stream)){
            int w=src.method_4307(),h=src.method_4323();
            var mask=new class_1011(w,h,false);
            var highlights=new class_1011(w,h,false);
            for(int x=0;x<w;x++)for(int y=0;y<h;y++){
                int c=src.method_61940(x,y);
                int a=c>>>24;
                int value=Math.min(255,(int)((c>>16&255)*.54+(c>>8&255)*.72));
                int gloss=Math.max(0,(c>>8&255)-135)*a/170;
                mask.method_61941(x,y,(a<<24)|(value*0x010101));
                highlights.method_61941(x,y,(gloss<<24)|0xffffff);
            }
            var manager=class_310.method_1551().method_1531();
            manager.method_4616(shade,new class_1043(mask));
            manager.method_4616(light,new class_1043(highlights));
            ready=true;
        }catch(java.io.IOException e){return false;}
        return true;
    }
    static void draw(class_332 g,int accent){
        if(accent==0xffff922b||!prepare()){
            StudioGui.picture(g,original,123,41,72,76,710,744);
            return;
        }
        g.method_25293(class_1921::method_62277,shade,123,41,0,0,72,76,710,744,710,744,accent);
        StudioGui.picture(g,light,123,41,72,76,710,744);
    }
}
