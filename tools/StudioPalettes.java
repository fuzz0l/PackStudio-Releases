import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import static java.lang.Math.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Build native Minecraft item models with the same use/cast/charge states as the base item. */
class StudioPalettes {
    record Palette(String id,String title,int dark,int mid,int bright,int light){
        int at(double t){
            t=clamp(t,0.,1.);
            if(t<.44)return mix(dark,mid,t/.44);
            if(t<.80)return mix(mid,bright,(t-.44)/.36);
            return mix(bright,light,(t-.80)/.20);
        }
    }
    static final Palette[] colors={
        new Palette("lagoon","Лагуна",0x11205b,0x087ae7,0x31ebff,0xd1ffff),
        new Palette("ruby","Рубин",0x380923,0xc41a38,0xff4841,0xffc7a8),
        new Palette("lilac","Аметист",0x250e59,0x7331dc,0xd782ff,0xffdbff),
        new Palette("jade","Нефрит",0x033139,0x048e76,0x44f69d,0xdaffbf),
        new Palette("sunset","Закат",0x461564,0xd12780,0xff8750,0xffedb0),
        new Palette("ice","Иней",0x213766,0x598ac6,0xbbe8ff,0xffffff),
        new Palette("peach","Сакура",0x5b184c,0xdc4b92,0xff9ec0,0xffebdc),
        new Palette("amber","Янтарь",0x4c180e,0xd0660e,0xffc52f,0xfff7ad),
        new Palette("ocean","Глубина",0x161039,0x3c33d9,0x488eff,0xa9eeff),
        new Palette("lime","Лайм",0x143519,0x58ab15,0xc3fa3c,0xffffbf),
        new Palette("dawn","Аврора",0x2d0b51,0x6451d8,0x43e1d6,0xb8ffec),
        new Palette("steel","Графит",0x0e101a,0x485267,0x9cadc5,0xf1f9ff)
    };
    static final String[] tools={"netherite_pickaxe","netherite_axe","netherite_shovel","netherite_hoe","crossbow","bow","fishing_rod"};
    static final String[] groups={"pickaxe","axe","lopata","motiga","arbalet","luk","udochka"};
    static final String[] misc="phantom_membrane ender_eye wind_charge end_crystal dried_kelp experience_bottle heart_of_the_sea snowball nether_star netherite_scrap prismarine_shard popped_chorus_fruit firework_rocket ender_pearl sugar".split(" ");
    static final String[][] blocks={{"tnt_side","tnt_top","tnt_bottom"},{"ancient_debris_side","ancient_debris_top","ancient_debris_top"},{"obsidian","obsidian","obsidian"}};
    static final int FRAMES=20;
    static final Pattern ITEM=Pattern.compile("\"minecraft:item/([a-z0-9_]+)\"");
    final ZipFile game;
    final Path out;
    final StringBuilder rows=new StringBuilder();
    StudioPalettes(ZipFile game,Path out){this.game=game;this.out=out;}
    static int mix(int a,int b,double t){
        int c=0;
        for(int i=0;i<24;i+=8)c|=(int)round((a>>i&255)*(1-t)+(b>>i&255)*t)<<i;
        return c;
    }
    static double luma(int c){return .28*(c>>16&255)+.57*(c>>8&255)+.15*(c&255);}
    byte[] read(String file)throws IOException{
        var entry=game.getEntry("assets/minecraft/"+file);
        if(entry==null)throw new FileNotFoundException(file);
        try(var in=game.getInputStream(entry)){return in.readAllBytes();}
    }
    Path dest(String name)throws IOException{
        var path=out.resolve(name);
        Files.createDirectories(path.getParent());
        return path;
    }
    void row(String group,Palette p,String code,String data){
        rows.append(String.join("\t",group,p.title,code,data,"Studio","")).append('\n');
    }
    void shade(Palette p,String base,String output,boolean item)throws IOException{
        var src=ImageIO.read(new ByteArrayInputStream(read("textures/"+base+".png")));
        int n=src.getWidth();
        boolean water=base.equals("block/water_still"),tile=water||base.endsWith("obsidian");
        var dst=new BufferedImage(n,n*FRAMES,BufferedImage.TYPE_INT_ARGB);
        double lo=255,hi=0;
        for(int x=0;x<n;x++)for(int y=0;y<n;y++){
            int c=src.getRGB(x,y);
            if((c>>>24)==0)continue;
            lo=min(lo,luma(c));hi=max(hi,luma(c));
        }
        for(int x=0;x<n;x++)for(int y=0;y<n;y++){
            double u=(x+.5)/n,v=(y+.5)/n;
            double pos=tile?.5+.24*sin(2*PI*u)+.24*cos(2*PI*v):(.55*u+.45*(1-v));
            for(int f=0;f<FRAMES;f++){
                int c=src.getRGB(x,y+(water?f*(src.getHeight()/n)/FRAMES*n:0));
                if((c>>>24)==0)continue;
                double level=clamp((luma(c)-lo)/max(1,hi-lo),0.,1.);
                double phase=f*2*PI/FRAMES;
                double gleam=pow(.5+.5*cos(phase-2*PI*pos),4);
                double t=.46*pos+.50*level+.17*gleam-.015;
                if(water)t=.31+.40*pos+.14*level+.14*gleam;
                if(base.endsWith("tnt_side")&&y>=5&&y<=10)t=level<.35?.015:.79+.18*level;
                int color=p.at(t);
                if(item&&level<.18)color=mix(p.dark,color,.16+level*3);
                if(item&&level>.8)color=mix(color,p.light,(level-.8)*2.1);
                dst.setRGB(x,y+f*n,(water?0xff000000:c&0xff000000)|color);
            }
        }
        ImageIO.write(dst,"png",dest("textures/"+output+".png").toFile());
        if(item)Files.writeString(dest("textures/"+output+".png.mcmeta"),"{\"animation\":{\"frametime\":3,\"interpolate\":true}}");
    }
    void item(Palette p,String group,String id)throws IOException{
        String prefix="prism/"+p.id+"_";
        String json=new String(read("items/"+id+".json"),UTF_8);
        var refs=ITEM.matcher(json);
        var variants=new LinkedHashSet<String>();
        while(refs.find())variants.add(refs.group(1));
        if(!variants.contains(id))throw new IOException(id);
        for(String variant:variants){
            String path="item/"+prefix+variant;
            shade(p,"item/"+(variant.equals("crossbow")?"crossbow_standby":variant),path,true);
            Files.writeString(dest("models/"+path+".json"),"{\"parent\":\"minecraft:item/"+variant+"\",\"textures\":{\"layer0\":\"packstudio_cergif:"+path+"\"}}");
        }
        Files.writeString(dest("items/"+prefix+id+".json"),refs.replaceAll("\"packstudio_cergif:item/"+prefix+"$1\""));
        row(group,p,prefix+id,"item/"+prefix+id);
    }
    void boss(Palette p)throws IOException{
        String code="bossbar/prism_"+p.id;
        for(String file:List.of("background","progress")){
            var image=new BufferedImage(182,5,BufferedImage.TYPE_INT_ARGB);
            for(int x=0;x<182;x++)for(int y=0;y<5;y++){
                boolean fill=file.equals("progress");
                double t=.42+.42*x/181.+(y==1?.16:y==3?-.1:0);
                int c=fill?p.at(t):mix(0x171625,p.dark,.42);
                if(y==0||y==4||x==0||x==181)c=fill?mix(p.dark,c,.22):0x100e17;
                image.setRGB(x,y,(x==0||x==181)&&(y==0||y==4)?0:0xff000000|c);
            }
            ImageIO.write(image,"png",dest("textures/gui/"+code+"/"+file+".png").toFile());
            if(file.equals("progress"))ImageIO.write(image,"png",dest("textures/gui/"+code+".png").toFile());
        }
        row("bossbar",p,code,"background,progress");
    }
    void build()throws IOException{
        for(Palette p:colors){
            for(int i=0;i<tools.length;i++)item(p,groups[i],tools[i]);
            for(int i=0;i<misc.length;i++)item(p,"prochee"+i,misc[i]);
            for(int i=0;i<blocks.length;i++){
                String code="block/prism_"+i+"_"+p.id;
                for(int face=0;face<3;face++)shade(p,"block/"+blocks[i][face],"gui/"+code+"/"+face,false);
                row("bloki"+i,p,code,"");
            }
            String code="water/prism_"+p.id;
            shade(p,"block/water_still","gui/"+code,false);
            row("water",p,code,"");
            boss(p);
        }
        Files.writeString(dest("palettes.tsv"),rows);
    }
    public static void main(String[] args)throws Exception{
        ImageIO.setUseCache(false);
        try(var z=new ZipFile(args[0])){new StudioPalettes(z,Path.of(args[1])).build();}
    }
}
