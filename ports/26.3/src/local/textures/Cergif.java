package local.textures;

import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import net.minecraft.resources.Identifier;

record Cergif(String code,String extra,boolean item) {
    static final String NS="packstudio_cergif",ROOT="/assets/"+NS+"/",PREFIX="Cergif · ";
    static final Map<String,Cergif> entries=new LinkedHashMap<>();
    private static final LinkedHashMap<String,BufferedImage> cache=new LinkedHashMap<>(16,.75f,true);
    static void clear(){cache.clear();}
    static String title(String label){int split=label.indexOf(" · ");return split<0?label:label.substring(split+3);}
    static Cergif find(Skin skin){
        if(skin.index()<0)return null;
        return entries.get(Catalog.sprite(skin.category(),skin.sub(),skin.index(),0));
    }
    static net.minecraft.resources.Identifier id(String path){return net.minecraft.resources.Identifier.fromNamespaceAndPath(NS,path);}
    String type(){return code.substring(0,code.indexOf('/'));}
    String key(){return code.substring(code.indexOf('/')+1);}
    static boolean exists(String path){return Bundle.exists(ROOT+path);}
    static BufferedImage image(String path){
        BufferedImage hit=cache.get(path);
        if(hit!=null)return hit;
        try(var stream=Bundle.open(ROOT+path)){
            if(stream==null)throw new FileNotFoundException(path);
            var image=ImageIO.read(stream);
            if(image==null)throw new IOException("Invalid "+path);
            cache.put(path,image);
            while(cache.size()>24)cache.pollFirstEntry();
            return image;
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static int[][] square(String path){
        var im=image(path);
        int n=Math.min(im.getHeight(),im.getWidth());
        int[][] out=new int[n][n];
        for(int x=0;x<n;x++)for(int y=0;y<n;y++)out[x][y]=im.getRGB(x,y);
        return out;
    }
    String equipment(int part){
        return "textures/entity/equipment/"+(part==2?"humanoid_leggings/":"humanoid/")+key()+".png";
    }
    // Read the front UV islands from the actual worn texture, including both arms/legs.
    private int[][] armor(int part){
        String icon="textures/gear/"+key()+"/"+part+".png";
        if(exists(icon))return square(icon);
        var src=image(equipment(part));
        int unit=Math.clamp(src.getWidth()/64,1,6);
        int[][] tile=new int[16*unit][16*unit];
        switch(part){
            case 0->panel(src,tile,8,8,8,8,4,4,false);
            case 1->{
                panel(src,tile,20,20,8,12,4,2,false);
                panel(src,tile,44,20,4,12,0,2,false);
                panel(src,tile,44,20,4,12,12,2,true);
            }
            case 2,3->{
                int h=part==2?12:6,y=part==2?20:26;
                panel(src,tile,4,y,4,h,3,8-h/2,false);
                panel(src,tile,4,y,4,h,9,8-h/2,true);
                if(part==2)panel(src,tile,20,30,8,2,4,2,false);
            }
        }
        return tile;
    }
    private static void panel(BufferedImage src,int[][] dst,int u,int v,int w,int h,int dx,int dy,boolean flip){
        int unit=dst.length/16;
        for(int x=0;x<w*unit;x++)for(int y=0;y<h*unit;y++){
            int i=(u*unit+(flip?w*unit-1-x:x))*src.getWidth()/(64*unit);
            int j=(v*unit+y)*Math.min(src.getHeight(),src.getWidth()/2)/(32*unit);
            dst[dx*unit+x][dy*unit+y]=src.getRGB(i,j);
        }
    }
    int glow(double phase){
        if(extra.equals("rainbow:"))return java.awt.Color.HSBtoRGB((float)phase,.87f,1);
        return Integer.parseInt(extra.substring("solid:".length()),16)|0xff000000;
    }
    int[][] pixels(int part,int face){
        String name=key();
        if(item){
            if(!extra.isEmpty())return square("textures/"+extra+".png");
            try(var in=Bundle.open(ROOT+"models/item/"+code+".json")){
                var root=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                if(root.has("textures"))for(var e:root.getAsJsonObject("textures").entrySet()){
                    String path=e.getValue().getAsString();
                    if(path.startsWith(NS+":"))return square("textures/"+path.substring(NS.length()+1)+".png");
                }
            }catch(java.io.IOException|java.io.UncheckedIOException ignored){}
            return new int[0][0];
        }
        if(type().equals("armor"))return armor(part);
        if(type().equals("block"))return square("textures/gui/"+code+"/"+(face==4?1:face==5?2:0)+".png");
        if(type().equals("water"))return square("textures/gui/"+code+".png");
        if(type().equals("fire"))return square("textures/gui/"+code+"/preview.png");
        if(type().equals("glow")){
            int[][] data=new int[32][32];
            for(int x=0;x<32;x++)for(int y=0;y<32;y++)
                if(Math.hypot(x-15.5,y-15.5)<12)data[x][y]=glow(x/64.);
            return data;
        }
        if(type().equals("grass")){
            var preview=image("textures/gui/grass/"+name+"/preview.png");
            int[][] tile=new int[84][84];
            for(int x=0;x<84;x++)for(int y=0;y<84;y++)tile[x][y]=preview.getRGB(x*64/84,y*64/84);
            return Catalog.face(tile,face);
        }
        String path=switch(type()){
            case "inventory"->"inv/"+name+"/preview";
            case "fire"->code+"/preview";
            case "hud","glint"->exists("textures/gui/"+code+"_preview.png")?code+"_preview":code;
            default->code;
        };
        var src=image("textures/gui/"+path+".png");
        if(type().equals("font")&&src.getWidth()>3*src.getHeight()){
            int w=src.getWidth(),h=src.getHeight(),cut=w/2,min=Integer.MAX_VALUE;
            for(int x=w/4;x<3*w/4;x++){
                int score=Math.abs(x-w*2/5);
                for(int dx=-2;dx<=2;dx++)for(int y=0;y<h;y++)
                    score+=(src.getRGB(x+dx,y)>>>24)*(3-Math.abs(dx));
                if(score<min){min=score;cut=x;}
            }
            int size=Math.max(cut,w-cut)+4;
            int[][] sample=new int[size][size];
            for(int x=0;x<w;x++)for(int y=0;y<h;y++){
                int u=x<cut?x+(size-cut)/2:x-cut+(size-w+cut)/2;
                sample[u][size/2+y+(x<cut?-h:0)]=src.getRGB(x,y);
            }
            return sample;
        }
        if(Math.max(src.getWidth(),src.getHeight())>128){
            double ratio=128./Math.max(src.getWidth(),src.getHeight());
            var scaled=new BufferedImage(Math.max(1,(int)Math.round(src.getWidth()*ratio)),
                Math.max(1,(int)Math.round(src.getHeight()*ratio)),BufferedImage.TYPE_INT_ARGB);
            var g=scaled.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src,0,0,scaled.getWidth(),scaled.getHeight(),null);g.dispose();
            src=scaled;
        }
        int n=Math.max(src.getWidth(),src.getHeight());
        int[][] out=new int[n][n];
        for(int x=0;x<src.getWidth();x++)for(int y=0;y<src.getHeight();y++)
            out[x+(n-src.getWidth())/2][y+(n-src.getHeight())/2]=src.getRGB(x,y);
        return out;
    }
}
