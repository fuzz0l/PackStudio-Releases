package local.textures;

import java.awt.Color;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.*;

public final class LiveTextures {
    private static final Map<String,Skin> active=new LinkedHashMap<>();
    private static final Map<String,class_2960> models=new HashMap<>();
    private static final Map<String,ItemMesh> items=new HashMap<>();
    private static final int[] talismans={7,4,3,6,2,0,1,5};
    private static final String[] stems={"крушител","карател","демон","раздор","мрак","тиран","вихр","ярост"};
    private static boolean initialized;
    private static class_2960 font;
    private static Cergif outline;
    private static class_2960 hitSound,totemSound;
    private static class_1799 navigationIcon;

    // Suppress replacements only for this one stack, never for a preview or a game item.
    static void drawIcon(class_332 gui,class_1799 stack){
        var previous=navigationIcon;
        navigationIcon=stack;
        try{gui.method_51427(stack,0,0);}finally{navigationIcon=previous;}
    }
    public static int outlineColor(int vanilla){
        return outline==null?vanilla:outline.glow((System.currentTimeMillis()%3600)/3600.);
    }
    public static class_2960 sound(class_2960 id){
        if(!id.method_12836().equals("minecraft")||MenuSound.previewing)return id;
        return switch(id.method_12832()){
            case "entity.player.attack.strong","entity.player.attack.weak","entity.player.attack.crit"->hitSound==null?id:hitSound;
            case "item.totem.use"->totemSound==null?id:totemSound;
            default->id;
        };
    }
    public static class_2960 font(class_2960 original){
        return font!=null&&original.method_12836().equals("minecraft")&&original.method_12832().equals("default")?font:original;
    }
    private static Path config(String file){return FabricLoader.getInstance().getConfigDir().resolve(file);}
    static Skin saved(String key){return active.get(key);}
    static class_2960 mc(String id){return class_2960.method_60655("minecraft",id);}
    static void tick(class_310 client){
        if(!initialized){
            if(client.method_18506()!=null||client.field_1755==null)return;
            initialized=true;
            loadIndication();
            loadState();
            Path file=config("packstudio.properties");
            if(Files.exists(file)){
                Properties options=new Properties();
                try(var in=Files.newBufferedReader(file)){
                    options.load(in);
                    for(var k:options.stringPropertyNames()){
                        try{
                            var skin=Skin.parse(options.getProperty(k));
                            if(k.equals(skin.key())||k.equals("category_8")&&skin.category()==8)active.put(skin.key(),skin);
                        }catch(RuntimeException invalid){System.err.println("[PackStudio] Skipped invalid selection "+k);}
                    }
                }catch(IOException|IllegalArgumentException ex){System.err.println("[PackStudio] "+ex);}
            }
            settings();
        }
        if(!active.isEmpty()&&TextureScreen.flags[0])WorldTextures.tick();
    }
    static void loadState(){
        Path file=config("packstudio-state.properties");
        if(!Files.exists(file))return;
        var p=new Properties();
        try(var in=Files.newBufferedReader(file)){
            p.load(in);
        }catch(IOException|IllegalArgumentException ex){
            System.err.println("[PackStudio] "+ex);
            return;
        }
        TextureScreen.loadState(p);
    }
    static void saveState(){
        var p=new Properties();
        TextureScreen.saveState(p);
        try{writeProperties(config("packstudio-state.properties"),p,"PackStudio State");}
        catch(IOException ex){System.err.println("[PackStudio] "+ex);}
    }
    private static void writeProperties(Path destination,Properties data,String comment)throws IOException{
        Files.createDirectories(destination.getParent());
        Path temporary=Files.createTempFile(destination.getParent(),"packstudio-",".tmp");
        try{
            try(var out=Files.newBufferedWriter(temporary)){data.store(out,comment);}
            try{Files.move(temporary,destination,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temporary,destination,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(temporary);}
    }
    private static void loadIndication(){
        Path file=config("packstudio-talismans.properties");
        var p=new Properties();
        try{
            if(!Files.exists(file)){
                for(int i=0;i<8;i++)p.setProperty(Integer.toString(i+1),TextureScreen.talismans[talismans[i]]);
                try(var out=Files.newBufferedWriter(file)){p.store(out,"custom_model_data[0] -> PackStudio");}
            }else{
                try(var in=Files.newBufferedReader(file)){p.load(in);}
                for(int i=0;i<8;i++){
                    int sub=Arrays.asList(TextureScreen.talismans).indexOf(p.getProperty(Integer.toString(i+1)));
                    if(sub>=0&&sub<8)talismans[i]=sub;
                }
            }
        }catch(IOException|IllegalArgumentException ex){System.err.println("[PackStudio] "+ex);}
    }
    static boolean apply(Collection<Skin> choices,boolean clear){
        for(Skin skin:choices){
            boolean remove=clear||skin.original();
            if(remove)active.remove(skin.key());else active.put(skin.key(),skin);
            if(TextureScreen.flags[0])refresh(skin,remove);
        }
        Properties options=new Properties();
        active.forEach((key,skin)->options.setProperty(key,skin.save()));
        try{
            writeProperties(config("packstudio.properties"),options,"PackStudio");
            saveState();
            return true;
        }catch(IOException ex){System.err.println("[PackStudio] "+ex);return false;}
    }
    static void settings(){
        for(var skin:active.values())refresh(skin,!TextureScreen.flags[0]);
    }
    private static void refresh(Skin skin,boolean remove){
        int cat=skin.category();
        if(cat==0||cat==1||cat==3||cat==4||cat==5||cat==9){
            int parts=cat==1&&skin.sub()==0?4:1;
            for(int part=0;part<parts;part++){
                String key=skin.key();
                if(parts==4)key=key.replace("chestplate",TextureScreen.armorParts[part]);
                var old=items.remove(key);
                if(old!=null)old.close();
                models.remove(key);
                if(!remove){
                    Variant variant=skin.model(part);
                    if(variant.nativeModel()&&(skin.alpha()==0||variant.imported().extra().isEmpty()))
                        models.put(key,Cergif.id(variant.grid()));
                    else items.put(key,new ItemMesh(key,variant,skin.alpha()));
                }
            }
            if(cat==1)Equipment.install(skin,remove);
        }else if(cat==8){
            var id=remove?null:Cergif.id(Cergif.find(skin).code());
            if(skin.sub()==0)hitSound=id;else totemSound=id;
        }else if(cat==14)outline=remove?null:Cergif.find(skin);
        else if(cat==19)font=remove?null:Cergif.id(Cergif.find(skin).key());
        else WorldTextures.install(skin,remove);
    }
    static String itemId(class_1799 stack){
        var id=class_7923.field_41178.method_10221(stack.method_7909());
        return id.method_12836().equals("minecraft")?id.method_12832():id.toString();
    }
    private static String customName(class_1799 stack){
        var name=stack.method_57824(class_9334.field_49631);
        return name==null?"":name.getString().toLowerCase(Locale.ROOT);
    }
    static int talisman(class_1799 stack){
        String label=customName(stack);
        for(int i=0;i<8;i++)if(label.contains(stems[i]))return i;
        var cmd=stack.method_57824(class_9334.field_49637);
        Float number=cmd==null?null:cmd.method_65362(0);
        return number!=null&&number>=1?talismans[Math.min(8,number.intValue())-1]:8;
    }
    static int potion(class_1799 stack){
        String label=customName(stack);
        if(label.contains("ассасин")||label.contains("assassin"))return 0;
        var data=stack.method_57824(class_9334.field_49651);
        if(data==null)return -1;
        int rgb=data.method_8064();
        float[] hsv=Color.RGBtoHSB(rgb>>16&255,rgb>>8&255,rgb&255,null);
        if(hsv[2]<.25f)return 0;
        if(hsv[1]<.19f)return 4;
        float hue=hsv[0]*360;
        if(hue<35||hue>=347)return 1;
        if(hue<157)return 3;
        if(hue<203)return 2;
        if(hue<285)return 5;
        return 6;
    }
    private static String resolve(class_1799 stack){
        String id=itemId(stack);
        if(id.equals("totem_of_undying"))id=Skin.key(5,talisman(stack),0);
        else if(id.equals("splash_potion")||id.equals("lingering_potion")||id.equals("potion")){
            int sub=potion(stack);
            if(sub<0)return null;
            id=Skin.key(9,sub,0);
        }
        return id;
    }
    private static boolean preview(class_2960 id){return id!=null&&Cergif.NS.equals(id.method_12836());}
    public static class_2960 model(class_2960 original,class_1799 stack){
        if(stack==navigationIcon||models.isEmpty()||preview(original))return original;
        return models.getOrDefault(resolve(stack),original);
    }
    static ItemMesh mesh(class_1799 stack){
        if(stack==navigationIcon||items.isEmpty()||stack.method_7960()||preview(stack.method_57824(class_9334.field_54199)))return null;
        return items.get(resolve(stack));
    }
    public static class_2960 trident(class_2960 original){
        var model=models.get("trident");
        if(model==null||!model.method_12832().startsWith("trident/"))return original;
        return Cergif.id("textures/entity/"+model.method_12832()+".png");
    }
    public static boolean foil(){
        Skin glint=active.get("category_2");
        return TextureScreen.flags[1]&&(!TextureScreen.flags[0]||glint==null||glint.index()!=1);
    }
    public static void replace(class_10444 state,class_1799 stack){
        if(!initialized||state.method_65606())return;
        ItemMesh mesh=mesh(stack);
        if(mesh==null&&foil())return;
        var access=(local.textures.mixin.StateAccess)(Object)state;
        var layers=access.packstudio$layers();
        if(mesh==null){
            for(int i=0;i<access.packstudio$count();i++)layers[i].method_65615(class_10444.class_10445.field_55341);
            return;
        }
        var first=layers[0];
        var model=((local.textures.mixin.LayerAccess)(Object)first).packstudio$model();
        access.packstudio$size(1);
        first.method_65612();
        first.method_65617(mesh,mesh,model);
        if(foil()&&stack.method_7958())first.method_65615(class_10444.class_10445.field_55342);
    }
}
