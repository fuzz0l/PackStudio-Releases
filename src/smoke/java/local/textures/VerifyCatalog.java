package local.textures;

import java.util.*;

public final class VerifyCatalog {
    private static void require(boolean value,String where){
        if(!value)throw new AssertionError(where);
    }
    public static void main(String[] args) throws Exception {
        var sheet=new java.awt.image.BufferedImage(840,20*70,1);
        var g=sheet.createGraphics();
        g.setColor(new java.awt.Color(0x17181c));g.fillRect(0,0,840,1400);
        int[] counts=new int[20];
        var seen=new HashSet<String>();
        var sources=new TreeMap<String,Integer>();
        for(int cat=0;cat<=19;cat++){
            for(int sub=0;sub<Catalog.items[cat].split(" ").length;sub++){
                var labels=Catalog.names(cat,sub);
                require(labels.size()==new HashSet<>(labels).size(),"Duplicate labels "+cat+"/"+sub);
                for(String label:labels){
                    if(Catalog.sprite(cat,sub,labels.indexOf(label),0).isEmpty())continue;
                    Skin skin=new Skin(cat,sub,0,label,0,0,0,0);
                    require(Skin.parse(skin.save()).equals(skin),label);
                    Cergif entry=Cergif.find(skin);
                    if(!seen.add(entry.code()))continue;
                    require(!Catalog.displayName(cat,sub,label).isBlank(),"Missing display title "+entry.code());
                    sources.merge(label.split(" · ",2)[0],1,Integer::sum);
                    var variant=skin.model(0);
                    if(cat==8){
                        require(Cergif.exists("sounds.json"),entry.code());
                        continue;
                    }
                    if(entry.item()){
                        require(variant.nativeModel()&&Cergif.exists("models/item/"+entry.code()+".json"),entry.code());
                        if(!entry.extra().isEmpty())require(Cergif.exists("textures/"+entry.extra()+".png"),entry.code());
                    }else {
                        int parts=cat==1?4:1;
                        for(int part=0;part<parts;part++){
                            int[][] pixels=skin.model(part).pixels(4);
                            require(pixels.length>0&&pixels.length==pixels[0].length,entry.code());
                            if(part==0&&counts[cat]<12){
                                int offset=70*counts[cat]++;
                                for(int x=0;x<64;x++)for(int y=0;y<64;y++){
                                    g.setColor(new java.awt.Color(pixels[x*pixels.length/64][y*pixels.length/64],true));
                                    g.fillRect(offset+x,cat*70+y,1,1);
                                }
                            }
                        }
                    }
                    if(cat==11)for(int i=0;i<6;i++)require(Cergif.exists("textures/"+entry.code()+"/panorama_"+i+".png"),entry.code());
                    if(cat==10)require(Cergif.exists("textures/gui/inv/"+entry.key()+"/inventory.png"),entry.code());
                }
            }
        }
        g.dispose();
        javax.imageio.ImageIO.write(sheet,"png",new java.io.File("build/categories.png"));
        require(seen.size()==Cergif.entries.size(),"Unreachable entries");
        require(sources.getOrDefault("Cergif",0)==1585,"Incomplete Cergif catalog");
        require(sources.getOrDefault("MawGram",0)>0&&sources.getOrDefault("Sekai",0)>0,"Missing collection");
        for(String name:Catalog.PACK_NAMES){
            require(sources.getOrDefault(name,0)==8,name);
            require(!Catalog.names(5,8).contains(name),"Plain totem "+name);
        }
        require(sources.getOrDefault("Glitchcore",0)==8,"Missing Glitchcore models");
        require(!Catalog.names(5,8).contains(Catalog.GLITCH),"Plain totem must be preserved");
        require(sources.getOrDefault("Studio",0)==324,"Incomplete gradients");
        for(int cat:new int[]{0,4,6,7,17})for(int sub=0;sub<Catalog.items[cat].split(" ").length;sub++){
            if(cat==0&&!List.of(1,2,3,4,6,7,9).contains(sub)||cat==6&&sub==3)continue;
            var options=Catalog.names(cat,sub);
            require(options.stream().filter(n->n.startsWith("Studio · ")).count()==12,"palette "+cat+"/"+sub);
            for(String label:options){
                if(!label.startsWith("Studio · "))continue;
                var entry=Cergif.find(new Skin(cat,sub,0,label,0,0,0,0));
                if(entry.item())require(Cergif.exists("textures/"+entry.extra()+".png.mcmeta"),entry.code());
                if(cat==17)for(String file:List.of("progress","background"))
                    require(Cergif.exists("textures/gui/"+entry.code()+"/"+file+".png"),entry.code());
            }
        }
        require(Catalog.names(8,0).size()==31&&Catalog.names(8,1).size()==17,"Sound groups");
        require(Catalog.names(8,0).stream().noneMatch(n->n.contains("Тотем")||n.contains("use totem")),"Totem in hits");
        require(Catalog.names(14,0).size()==20,"Glow presets");
        var animated=Cergif.entries.values().stream().filter(e->e.type().equals("glow")&&!e.extra().startsWith("solid:")).toList();
        require(animated.size()==1&&animated.getFirst().key().equals("rainbow"),"Unexpected animated outline");
        for(String code:Catalog.indications)require(code!=null&&seen.contains(code),"Missing totem "+code);
        System.out.println("Verified "+seen.size()+" variants "+sources);
    }
}
