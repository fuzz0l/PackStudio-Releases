package local.textures;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import net.minecraft.*;

// A stable material/geometry key shared by the card, search results and inspector.
record Variant(String item,String grid,int tint,int detail,int shade) {
    private static final String ROOT="/assets/localtexturestudio/";
    static final int[] potions={0x252326,0x9b2623,0x1af4ff,0x5bc633,0xe6e6e9,0x283ad3,0xeb5181};
    static final int[] notes={0x9e53fa,0x41c575,0xf34a4c,0xff9834,0x4f87ff,0x29ced2,0xe060b9,0xffce42,0x9fec41,0x8770e3,0xeeeef1,0x6f9eae,0xfb7185,0xbf884e,0x526088,0x585360,0xe7a943,0xb7e6fb,0xd8ce92,0xb71548};
    private static final Map<String,int[][]> sources=new HashMap<>();
    static void clear(){sources.clear();Catalog.clear();}
    static Variant plain(String item){return new Variant(item,"",0,0,0);}
    static Variant choose(String id,int cat,int sub,int index,int part,int[] colors){
        if(index<0)return plain(id);
        String code=Catalog.sprite(cat,sub,index,part);
        if(cat==8)return new Variant("note_block","",index<notes.length?notes[index]:java.awt.Color.HSBtoRGB((float)((index*.618034)%1),.68f,1)&0xffffff,index,0);
        if(cat==9&&code.isEmpty())return new Variant(id,"",potions[sub],0,0);
        if(code.isEmpty())return plain(cat==5?"totem_of_undying":id);
        return new Variant(id,code,0,part,0);
    }
    boolean cube(){return switch(item){
        case "tnt","ancient_debris","obsidian","grass_block","note_block"->true;
        case "chest"->grid.isEmpty();
        default->false;
    };}
    static int[][] read(String path){
        try{
            if(path.equals("bases/shield")){
                int[][] cells=new int[16][16];
                for(int x=2;x<14;x++)for(int y=0;y<16;y++){
                    int end=15-Math.abs(2*x-15)/4;
                    if(y>end)continue;
                    cells[x][y]=x==2||y==0?0xffb7bac2:x==13||y==end?0xff565963:
                        new int[]{0xff59371e,0xff86532b,0xff946236,0xff7c4c28}[(x-2)%4];
                }
                return cells;
            }
            InputStream raw=Variant.class.getResourceAsStream(ROOT+"textures/"+path+".png");
            if(raw==null){
                String gamePath=path.replace("bases/","item/");
                var res=net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft","textures/"+gamePath+".png"));
                if(res.isEmpty())return new int[0][0];
                raw=res.get().open();
            }
            try(var in=raw){
                var image=ImageIO.read(in);
                int[][] cells=new int[16][16];
                for(int i=0;i<16;i++)for(int j=0;j<16;j++)
                    cells[i][j]=image.getRGB(i*image.getWidth()/16,j*Math.min(image.getWidth(),image.getHeight())/16);
                return cells;
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    private static int[][] load(String path){return sources.computeIfAbsent(path,Variant::read);}
    private static int color(int c,int tone,int boost){
        int l=(int)(.3*(c>>16&255)+.55*(c>>8&255)+.15*(c&255));
        int value=Math.min(340,boost+l*6/5);
        int rgb=c&0xff000000;
        for(int i=0;i<24;i+=8){
            int base=tone>>i&255;
            int shaded=value<=210?base*value/210:base+(255-base)*(value-210)/130;
            rgb|=shaded<<i;
        }
        return rgb;
    }
    Cergif imported(){return Cergif.entries.get(grid);}
    boolean nativeModel(){return imported()!=null&&imported().item();}
    int[][] pixels(int face){
        var source=imported();
        if(source!=null)return source.pixels(detail,face);
        if(item.equals("splash_potion")&&tint!=0){
            int[][] bottle=load("bases/splash_potion"),liquid=load("bases/potion_overlay");
            if(bottle.length==0||liquid.length==0)return bottle;
            int[][] result=new int[16][16];
            for(int x=0;x<16;x++)for(int y=0;y<16;y++){
                int glass=bottle[x][y];
                result[x][y]=(glass>>>24)>0?glass:color(liquid[x][y],tint,0);
            }
            return result;
        }
        if(!cube())return load((item.startsWith("chip_")?"item/":"bases/")+item);
        String base=switch(item){
            case "tnt"->face==4?"tnt_top":face==5?"tnt_bottom":"tnt_side";
            case "ancient_debris"->face>=4?"ancient_debris_top":"ancient_debris_side";
            case "grass_block"->face==4?"grass_block_top":face==5?"dirt":"grass_block_side";
            case "chest"->"oak_planks";
            default->item;
        };
        int[][] src;
        if(item.equals("note_block")){
            src=new int[16][16];
            for(int x=0;x<16;x++)for(int y=0;y<16;y++){
                int edge=Math.min(Math.min(x,15-x),Math.min(y,15-y));
                int value=edge==0?38:edge==1?(x==1||y==1?220:95):
                    edge==2?58:((x+y)%2==0?77:147);
                if(face>=4&&y==7&&x>=4&&x<=11)value=11;
                src[x][y]=0xff000000|value*0x010101;
            }
        }else src=load("block/"+base);
        int tone=item.equals("grass_block")&&face==4?0x75b744:tint;
        if(tone==0)return src;
        int[][] result=new int[src.length][src.length];
        for(int x=0;x<src.length;x++)for(int y=0;y<src.length;y++)
            result[x][y]=color(src[x][y],tone,18);
        if(item.equals("note_block")&&face<4){
            int n=src.length;
            for(int x=0;x<n;x++)for(int y=0;y<n;y++){
                int u=x*16/n,v=y*16/n;
                boolean twin=(detail&1)!=0;
                boolean stem=u==10&&v>=4&&v<=10||twin&&u==6&&v>=5&&v<=11;
                boolean flag=twin?u>=6&&u<=10&&v==5-(u-6)/3:u>=10&&u<=12&&v==u-6;
                if(stem||flag||Math.hypot(u-9,v-10)<1.6||twin&&Math.hypot(u-5,v-11)<1.6)
                    result[x][y]=0xfffff4cf;
            }
        }
        return result;
    }
}
