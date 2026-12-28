package local.textures;

import java.io.*;
import java.util.*;
import net.minecraft.*;

public final class Equipment {
    private static final Map<String,class_2960> textures=new HashMap<>();
    public static boolean hideTrim(){return TextureScreen.flags[2];}
    public static class_2960 texture(class_1799 stack){
        return textures.isEmpty()?null:textures.get(LiveTextures.itemId(stack));
    }
    static void install(Skin choice,boolean remove){
        boolean wings=choice.sub()==1;
        var manager=class_310.method_1551().method_1531();
        for(int i=0;i<(wings?1:4);i++){
            var model=choice.model(i);
            String key=model.item();
            var old=textures.remove(key);
            if(old!=null&&!old.method_12836().equals(Cergif.NS))manager.method_4615(old);
            if(remove)continue;
            if(wings&&model.imported()!=null&&model.imported().type().equals("elytra")){
                textures.put(key,Cergif.id("textures/gui/"+model.grid()+".png"));
                continue;
            }
            if(model.imported()!=null&&!wings){
                textures.put(key,Cergif.id(model.imported().equipment(i)));
                continue;
            }
            String mask=wings?"wings/elytra":i==2?"humanoid_leggings/netherite":"humanoid/netherite";
            var asset=class_310.method_1551().method_1478().method_14486(LiveTextures.mc("textures/entity/equipment/"+mask+".png"));
            if(asset.isEmpty())continue;
            try(var in=asset.get().method_14482();var base=class_1011.method_4309(in)){
                var id=StudioGui.id("live/worn/"+key);
                var pixels=project(base,model.pixels(0),wings?4:i);
                manager.method_4616(id,new class_1043(pixels));
                textures.put(key,id);
            }catch(IOException e){System.err.println("[PackStudio] "+e);}
        }
    }
    // Project the visible motif onto the front panel, continuing its palette
    // around the original UV islands. The material mask preserves eyes and joints.
    private static class_1011 project(class_1011 base,int[][] source,int piece){
        int n=source.length,l=n,r=0,t=n,b=0;
        long red=0,green=0,blue=0,count=0;
        for(int i=0;i<n;i++)for(int j=0;j<n;j++){
            int c=source[i][j];
            if((c>>>24)<130)continue;
            l=Math.min(l,i);r=Math.max(r,i);t=Math.min(t,j);b=Math.max(b,j);
            red+=c>>16&255;green+=c>>8&255;blue+=c&255;count++;
        }
        count=Math.max(1,count);
        int mean=(int)(red/count)<<16|(int)(green/count)<<8|(int)(blue/count);
        int[] panel=switch(piece){
            case 0->new int[]{8,8,8,8}; case 1->new int[]{20,20,8,12};
            case 2->new int[]{4,20,4,12}; case 3->new int[]{4,26,4,6};
            default->new int[]{24,2,10,20};
        };
        var dst=new class_1011(256,128,false);
        for(int x=0;x<256;x++)for(int y=0;y<128;y++){
            int mask=base.method_61940(x*base.method_4307()/256,y*base.method_4323()/128);
            if((mask>>>24)<64){dst.method_61941(x,y,0);continue;}
            double u=(x/4.-panel[0])/panel[2],v=(y/4.-panel[1])/panel[3];
            int rgb=Relief.shade(mean,.57+(mask>>8&255)/150.);
            if(u>=0&&u<1&&v>=0&&v<1&&r>=l&&b>=t){
                int pixel=source[l+(int)(u*(r-l+1)*(piece>=2?.5:1))][t+(int)(v*(b-t+1))];
                if((pixel>>>24)>110)rgb=pixel|0xff000000;
            }
            dst.method_61941(x,y,rgb);
        }
        return dst;
    }
}
