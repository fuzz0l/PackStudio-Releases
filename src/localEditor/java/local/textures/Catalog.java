package local.textures;

import java.io.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Catalog {
    static final String[] items=("netherite_sword netherite_pickaxe netherite_axe netherite_shovel netherite_hoe mace crossbow bow trident fishing_rod shield,netherite_chestplate elytra,enchanted_book,golden_apple golden_carrot chorus_fruit cooked_beef enchanted_golden_apple apple,phantom_membrane ender_eye wind_charge end_crystal dried_kelp experience_bottle heart_of_the_sea snowball nether_star netherite_scrap prismarine_shard popped_chorus_fruit firework_rocket ender_pearl sugar,chip_krushitel chip_karatel chip_demona chip_razdora chip_mraka chip_tirana chip_vihrya chip_yarost totem_of_undying,tnt ancient_debris obsidian grass_block,water_bucket,iron_sword totem_of_undying,"+"splash_potion ".repeat(7)+",chest,feather,fire_charge,nether_star,glowstone_dust,golden_apple,item_frame,potion,spyglass,writable_book").split(",");
    static final String[] armorParts={"helmet","chestplate","leggings","boots"};

    private static final String[] tags={"crusher","punisher","demon","discord","dark","tyrant","whirl","fury"};
    static final String GLITCH="Glitchcore";
    static final String[] PACK_NAMES={"Шестерни","TikTok","Люкс","Снежный шар","Сияние","Праздничные шапки","Хэллоуин","Призрак","Дед Мороз","Графит","Молния","Зимняя искра","Архив","Звёздная пыль"};
    static final String[] PACK_IDS="gears tiktok lux snowglobe light festive halloween ghost santa graphite bolt winter archive stardust".split(" ");
    static boolean indication(String label){return GLITCH.equals(label)||Arrays.asList(PACK_NAMES).contains(label);}
    private static void indicationSet(String label,String prefix){
        for(int i=0;i<CMD_SUB.length;i++){
            String code="totem/"+prefix+"/"+(i+1);
            Cergif.entries.put(code,new Cergif(code,"item/"+code,true));
            add(key(5,CMD_SUB[i]),label,code);
        }
    }
    static final int[] CMD_SUB={7,4,3,6,2,0,1,5};
    static final String[] indications=new String[8];
    private static final String[] weapons="sword pickaxe axe lopata motiga mace arbalet luk trezubec udochka shiled".split(" ");
    private static final Map<String,String> displayNames=loadDisplayNames();
    private static Map<String,String> loadDisplayNames(){
        var result=new HashMap<String,String>();
        try(var raw=Catalog.class.getResourceAsStream("/assets/localtexturestudio/display-names.tsv")){
            if(raw==null)return result;
            try(var in=new BufferedReader(new InputStreamReader(raw,UTF_8))){
                for(String line;(line=in.readLine())!=null;){
                    String[] row=line.split("\\t",2);
                    if(row.length==2)result.put(row[0],row[1]);
                }
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        return result;
    }
    static String displayName(int cat,int sub,String label){
        int index=names(cat,sub).indexOf(label);
        if(index<0)return Cergif.title(label);
        String code=sprite(cat,sub,index,0);
        String title=displayNames.getOrDefault(code,Cergif.title(label));
        return cat==8?title.replaceFirst("^(Крит|Тотем) · ",""):title;
    }
    private static final Map<String,List<String>> names=new HashMap<>();
    private static final Map<String,List<String>> sprites=new HashMap<>();

    private static String key(int cat,int sub){
        return switch(cat){
            case 0->weapons[sub]; case 1->sub==0?"armor":"elytra"; case 2->"glint";
            case 3->"eda"+sub; case 4->"prochee"+sub; case 5->"talisman"+sub;
            case 6->"bloki"+sub; case 7->"water"; case 8->sub==0?"sound_hits":"sound_totems"; case 9->"baff"+sub;
            case 10->"inventory"; case 11->"sky"; case 12->"fire"; case 13->"particle";
            case 14->"svechenie"; case 15->"sitost"; case 16->"hotbar"; case 17->"bossbar";
            case 18->"crosshair"; default->"fonts";
        };
    }
    private static void add(String key,String label,String sprite){
        var options=names.computeIfAbsent(key,k->new ArrayList<>());
        String name=label;
        for(int suffix=2;options.contains(name);suffix++)name=label+" · "+suffix;
        options.add(name);
        sprites.computeIfAbsent(key,k->new ArrayList<>()).add(sprite);
    }
    static {
        for(int cat=0;cat<items.length;cat++)for(int sub=0;sub<items[cat].split(" ").length;sub++)
            add(key(cat,sub),cat==9?"Как на сервере":cat==14?"Выкл":"Обычный","");
        add("glint","Без глинта","");
        if(Bundle.exists(Cergif.ROOT+"catalog.tsv")){
            indicationSet(GLITCH,"glitchcore");
            for(int i=0;i<PACK_IDS.length;i++)indicationSet(PACK_NAMES[i],"indications/"+PACK_IDS[i]);
            load("palettes.tsv");
            load("catalog.tsv");
        }
    }
    private static void load(String resource){
        try(var in=new BufferedReader(new InputStreamReader(Bundle.open(Cergif.ROOT+resource),UTF_8))){
            for(String line;(line=in.readLine())!=null;){
                String[] row=line.split("\t",-1);
                String group=row[0],label=row[4]+" · "+row[1],code=row[2];
                boolean item=Cergif.exists("items/"+code+".json");
                if(Cergif.entries.put(code,new Cergif(code,row[3],item))!=null)
                    throw new IllegalStateException("Duplicate code "+code);
                if(group.equals("talisman")){
                    int target=Arrays.asList(tags).indexOf(row[5]);
                    if(target>=0&&indications[target]==null)indications[target]=code;
                    for(int t=0;t<9;t++)add("talisman"+t,label,code);
                }else if(group.equals("baff")){
                    for(int t=0;t<7;t++)add("baff"+t,label,code);
                }else{
                    if(!names.containsKey(group))throw new IllegalStateException("Unknown group "+group);
                    add(group,label,code);
                }
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static List<String> names(int cat,int sub){return names.get(key(cat,sub));}
    static int defaultIndex(int cat){return 0;}
    static String sprite(int cat,int sub,int index,int part){return sprites.get(key(cat,sub)).get(index);}
    static void clear(){Cergif.clear();}
    // Invert the isometric projection of the two visible sides and the top.
    static int[][] face(int[][] src,int face){
        int n=32;
        var pixels=new int[n][n];
        for(int x=0;x<n;x++)for(int y=0;y<n;y++){
            double u=(x+.5)/n,v=(y+.5)/n;
            double px,py;
            if(face>=4){
                px=35*(u-v);
                py=-38+17*(u+v);
            }else{
                px=face%2==0?35*(u-1):35*u;
                py=-4-Math.abs(px)*.49+42*v;
            }
            int c=src[42+(int)Math.round(px)][42+(int)Math.round(py)];
            pixels[x][y]=Relief.shade(c,face>=4?1:face%2==0?1.12:1.35);
        }
        return pixels;
    }
}
