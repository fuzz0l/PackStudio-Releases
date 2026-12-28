package local.textures;

import java.util.*;
import net.minecraft.*;

public final class HudSkins {
    private static final Map<class_2960,class_2960> sprites=new HashMap<>();
    private static final class_2960 inventory=LiveTextures.mc("textures/gui/container/inventory.png");
    private static final Map<class_2960,class_2960> appleSkin=new HashMap<>();
    public static class_2960 sprite(class_2960 original){
        return original.method_12836().equals("appleskin")?appleSkin.get(original):sprites.get(original);
    }
    public static class_2960 background(class_2960 original){
        return original.equals(inventory)?sprites.getOrDefault(inventory,original):appleSkin.getOrDefault(original,original);
    }
    private interface Sample {int color(int x,int y);}
    private static void set(String name,int w,int h,Skin choice,Sample sample){
        var source=LiveTextures.mc(name);
        var manager=class_310.method_1551().method_1531();
        var old=sprites.remove(source);
        if(old!=null)manager.method_4615(old);
        if(choice==null)return;
        var pixels=new class_1011(w,h,false);
        for(int x=0;x<w;x++)for(int y=0;y<h;y++){
            int c=sample.color(x,y);
            pixels.method_61941(x,y,c&0xffffff|((c>>>24)*(100-choice.alpha())/100)<<24);
        }
        var id=StudioGui.id("live/gui/"+name);
        manager.method_4616(id,new class_1043(pixels));
        sprites.put(source,id);
    }
    private static final Map<Integer,Set<String>> importedBars=new HashMap<>();
    private static final Set<String> importedHud=new HashSet<>();
    private static void source(String name,Skin skin,String path){
        if(skin==null){set(name,1,1,null,null);return;}
        var src=Cergif.image(path);
        set(name,src.getWidth(),src.getHeight(),skin,src::getRGB);
    }
    static void install(Skin choice,boolean reset){
        Skin skin=reset?null:choice;
        var pack=reset?null:Cergif.find(choice);
        if(choice.category()==16||choice.category()==17||choice.category()==18){
            int category=choice.category();
            var installed=importedBars.computeIfAbsent(category,k->new HashSet<>());
            for(String old:installed)source(old,null,null);
            installed.clear();
            if(pack==null)return;
            if(category==18){
                installed.add("hud/crosshair");
                source("hud/crosshair",skin,"textures/gui/"+pack.code()+".png");
            }else if(pack.code().startsWith("bossbar/prism_")){
                for(String color:"pink blue red green yellow purple white".split(" ")){
                    for(String part:List.of("background","progress")){
                        String sprite="boss_bar/"+color+"_"+part;
                        source(sprite,skin,"textures/gui/"+pack.code()+"/"+part+".png");
                        installed.add(sprite);
                    }
                }
            }else for(String entry:pack.extra().split(",")){
                String sprite=(category==16?"hud/":"boss_bar/")+entry;
                source(sprite,skin,"textures/gui/"+pack.code()+"/"+entry+".png");
                installed.add(sprite);
            }
            return;
        }
        if(choice.category()==15){
            appleSkin.clear();
            for(String name:importedHud)source(name,null,null);
            importedHud.clear();
            if(pack!=null){
                for(String type:"empty half full".split(" ")){
                    source("hud/food_"+type,null,null);
                    source("hud/food_"+type+"_hunger",null,null);
                }
                for(String file:new String[]{"textures/icons.png","textures/gui/sprites/tooltip_hunger_outline.png"}){
                    String path=pack.code()+"/appleskin/"+file;
                    if(!Cergif.exists(path))continue;
                    appleSkin.put(class_2960.method_60655("appleskin",file),Cergif.id(path));
                    if(file.contains("tooltip"))appleSkin.put(class_2960.method_60655("appleskin","tooltip_hunger_outline"),Cergif.id(path));
                }
                if(pack.extra().isEmpty())return;
                for(String file:pack.extra().split(",")){
                    String name="hud/"+file;
                    source(name,skin,"textures/gui/"+pack.code()+"/"+file+".png");
                    importedHud.add(name);
                }
                return;
            }
        }
        if(choice.category()==10)
            source(inventory.method_12832(),skin,pack==null?null:"textures/gui/inv/"+pack.key()+"/inventory.png");
    }
}
