package local.textures;

import java.util.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.*;
import local.textures.mixin.AtlasMixin;
import static local.textures.LiveTextures.mc;

/** Patch only the selected sprite's region. Minecraft retains the original
 * sprite, mipmaps, resource-pack metadata and animation for an instant reset. */
public final class WorldTextures {
    private static final Map<net.minecraft.resources.Identifier,Patch> patches=new HashMap<>();
    private static final Set<String> glints=new HashSet<>();
    private static final String[] particles={"critical_hit","enchanted_hit","damage"};
    private static final net.minecraft.resources.Identifier sky=StudioGui.id("live/sky");
    private static final Set<String> importedParticles=new HashSet<>();
    public static volatile boolean grass,water;
    public static volatile int grassTint=0xffffff;
    private static net.minecraft.client.renderer.texture.TextureManager manager(){return net.minecraft.client.Minecraft.getInstance().getTextureManager();}
    private static final class Patch implements AutoCloseable {
        final net.minecraft.client.renderer.texture.TextureAtlas atlas;
        final net.minecraft.client.renderer.texture.TextureAtlasSprite sprite;
        final com.mojang.blaze3d.platform.NativeImage[][] frames;
        final int[][] pixels;
        final java.awt.image.BufferedImage strip;
        final int opacity;
        final String path;
        Patch(net.minecraft.client.renderer.texture.TextureAtlas atlas,net.minecraft.client.renderer.texture.TextureAtlasSprite sprite,int[][] pixels,int opacity,String path,java.awt.image.BufferedImage strip){
            this.strip=strip;
            this.atlas=atlas;this.sprite=sprite;this.pixels=pixels;this.opacity=opacity;this.path=path;
            boolean fluid=path.startsWith("block/water"),fire=path.startsWith("block/fire");
            int levels=((AtlasMixin)(Object)atlas).packstudio$levels()+1;
            int w=sprite.contents().width(),h=sprite.contents().height();
            int count=strip==null?12:Math.max(1,strip.getHeight()/strip.getWidth());
            frames=new com.mojang.blaze3d.platform.NativeImage[(fluid||fire||strip!=null)&&w<=128&&h<=128?count:1][levels];
            for(int f=0;f<frames.length;f++){
                if(strip!=null){
                    int size=strip.getWidth();
                    pixels=new int[size][size];
                    for(int i=0;i<size;i++)for(int j=0;j<size;j++)pixels[i][j]=strip.getRGB(i,f*size+j);
                }
                int width=w,height=h;
                for(int l=0;l<levels;l++){
                    var image=new com.mojang.blaze3d.platform.NativeImage(width,height,false);
                    frames[f][l]=image;
                    for(int x=0;x<width;x++)for(int y=0;y<height;y++){
                        double u=(x+.5)/width,v=(y+.5)/height;
                        double phase=2*Math.PI*f/frames.length;
                        if(fluid&&strip==null){
                            u=.08+u*.84+.035*Math.sin(v*6.28+phase);
                            v=.08+v*.84+.035*Math.cos(u*6.28+phase);
                        }else if(fire&&strip==null){
                            u=.025+.95*u+.038*(1-v)*Math.sin(phase+v*10);
                            v=.025+.94*v+.04*(1-v)*Math.cos(phase+u*12);
                        }
                        int c=sample(pixels,u,v,width,height);
                        image.setPixel(x,y,c&0xffffff|((c>>>24)*opacity/100)<<24);
                    }
                    width=Math.max(1,width/2);height=Math.max(1,height/2);
                }
            }
        }
        void upload(){
            int f=(int)((System.currentTimeMillis()/(strip!=null&&!path.startsWith("block/fire")?150:90))%frames.length);
            for(int i=0;i<frames[f].length;i++)
                RenderSystem.getDevice().createCommandEncoder().writeToTexture(atlas.getTexture(),frames[f][i],i,0,sprite.getX()>>i,sprite.getY()>>i,frames[f][i].getWidth(),frames[f][i].getHeight(),0,0);
        }
        public void close(){for(var frame:frames)for(var level:frame)level.close();}
    }
    private static int sample(int[][] src,double u,double v,int w,int h){
        int n=src.length;
        int x0=Math.clamp((int)Math.round((u-.5/w)*n),0,n-1),y0=Math.clamp((int)Math.round((v-.5/h)*n),0,n-1);
        int x1=Math.clamp((int)Math.round((u+.5/w)*n),x0+1,n),y1=Math.clamp((int)Math.round((v+.5/h)*n),y0+1,n);
        int a=0,r=0,g=0,b=0;
        for(int x=x0;x<x1;x++)for(int y=y0;y<y1;y++){
            int c=src[x][y],weight=c>>>24;
            a+=weight;r+=weight*(c>>16&255);g+=weight*(c>>8&255);b+=weight*(c&255);
        }
        return a==0?0:a/((x1-x0)*(y1-y0))<<24|r/a<<16|g/a<<8|b/a;
    }
    static void tick(){
        for(var e:new ArrayList<>(patches.entrySet())){
            Patch old=e.getValue();
            if(old.atlas.getSprite(e.getKey())!=old.sprite)patch(old.path,old.pixels,old.opacity,old.strip);
        }
    }
    // Called after vanilla has uploaded its animated frames and bound this atlas.
    public static void animate(net.minecraft.client.renderer.texture.TextureAtlas atlas){
        for(Patch p:patches.values())if(p.atlas==atlas&&p.frames.length>1&&p.atlas.getSprite(p.sprite.contents().name())==p.sprite)p.upload();
    }
    private static void patch(String path,int[][] pixels,int opacity){
        patch(path,pixels,opacity,null);
    }
    private static void patch(String path,int[][] pixels,int opacity,java.awt.image.BufferedImage strip){
        var id=mc(path);
        Patch previous=patches.remove(id);
        if(previous!=null)previous.close();
        var location=path.startsWith("block/")?net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS:net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES;
        if(!(manager().getTexture(location) instanceof net.minecraft.client.renderer.texture.TextureAtlas atlas))return;
        var sprite=atlas.getSprite(id);
        if(sprite==null||!id.equals(sprite.contents().name())){
            System.err.println("[PackStudio] Missing sprite "+id+" in "+location);
            return;
        }
        
        if(pixels==null&&strip==null){for(int level=0;level<=((AtlasMixin)(Object)atlas).packstudio$levels();level++)sprite.uploadFirstFrame(atlas.getTexture(),level);return;}
        Patch patch=new Patch(atlas,sprite,pixels,opacity,path,strip);
        patches.put(id,patch);patch.upload();
    }
    private static void block(Skin skin,boolean remove,String path,int face){
        var pack=remove?null:Cergif.find(skin);
        if(pack!=null&&pack.code().startsWith("block/prism_")){
            int side=face==4?1:face==5?2:0;
            patch("block/"+path,null,100,Cergif.image("textures/gui/"+pack.code()+"/"+side+".png"));
        }else patch("block/"+path,remove?null:skin.model(0).pixels(face),100);
    }
    private static void retint(){
        var client=net.minecraft.client.Minecraft.getInstance();
        if(client.player==null||client.level==null)return;
        var pos=client.player.blockPosition();
        int x=pos.getX()>>4,z=pos.getZ()>>4,r=client.options.getEffectiveRenderDistance();
        client.levelRenderer.allChanged();
    }
    static void install(Skin skin,boolean remove){
        var pack=remove?null:Cergif.find(skin);
        switch(skin.category()){
            case 2->glint(skin,remove);
            case 6->{
                switch(skin.sub()){
                    case 0->{
                        block(skin,remove,"tnt_top",4);block(skin,remove,"tnt_side",0);block(skin,remove,"tnt_bottom",5);
                    }
                    case 1->{
                        block(skin,remove,"ancient_debris_top",4);block(skin,remove,"ancient_debris_side",0);
                    }
                    case 2->block(skin,remove,"obsidian",0);
                    case 3->{
                        int oldTint=grassTint;
                        boolean tintOnly=pack!=null&&pack.type().equals("grass");
                        grassTint=!tintOnly?0xffffff:Cergif.image("textures/gui/"+pack.code()+"/grass.png").getRGB(51,153)&0xffffff;
                        if(grass&&!remove&&grassTint!=oldTint)retint();
                        boolean vanilla=remove||tintOnly;
                        block(skin,vanilla,"grass_block_top",4);block(skin,vanilla,"grass_block_side",0);
                        patch("block/grass_block_side_overlay",vanilla?null:new int[16][16],100);
                        if(grass==remove){grass=!remove;retint();}
                    }
                }
            }
            case 7->{
                var strip=pack!=null&&pack.code().startsWith("water/prism_")?Cergif.image("textures/gui/"+pack.code()+".png"):null;
                int[][] pixels=remove||strip!=null?null:skin.model(0).pixels(0);
                for(String path:new String[]{"water_still","water_flow","water_overlay"})
                    patch("block/"+path,pixels,skin.name().equals("Прозрачная")?32:72,strip);
                if(water==remove){water=!remove;retint();}
            }
            case 11->SkyManager.selection=pack==null||skin.alpha()>=100?"":pack.code();
            case 12->{
                if(pack!=null){
                    for(int i=0;i<2;i++)patch("block/fire_"+i,null,100-skin.alpha(),
                        Cergif.image("textures/gui/"+pack.code()+"/fire_"+i+".png"));
                    return;
                }
                int[][] pixels=remove?null:skin.model(0).pixels(0);
                for(int i=0;i<2;i++)patch("block/fire_"+i,pixels,100-skin.alpha());
            }
            case 13->{
                for(String path:importedParticles)patch(path,null,100);
                importedParticles.clear();
                if(pack!=null){
                    for(String path:particles)patch(path,null,100);
                    for(String name:pack.extra().split(",")){
                        var atlas=(net.minecraft.client.renderer.texture.TextureAtlas)manager().getTexture(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES);
                        if(!atlas.getSprite(mc(name)).contents().name().equals(mc(name)))continue;
                        patch(name,Cergif.square("particles/"+pack.key()+"/"+name+".png"),100-skin.alpha());
                        importedParticles.add(name);
                    }
                    return;
                }
                int[][] pixels=remove?null:skin.model(0).pixels(0);
                for(String id:particles)patch(id,pixels,100-skin.alpha());
            }
            default->HudSkins.install(skin,remove);
        }
    }
    private static void glint(Skin skin,boolean remove){
        int index=skin.index();
        for(var id:new net.minecraft.resources.Identifier[]{mc("textures/misc/enchanted_glint_entity.png"),mc("textures/misc/enchanted_glint_item.png")}){
            if(glints.remove(id.toString()))manager().release(id);
            if(remove||index<2)continue;
            var pack=Cergif.find(skin);
            if(pack!=null){
                var source=Cergif.image("textures/gui/"+pack.code()+".png");
                int n=Math.min(source.getWidth(),source.getHeight());
                var data=new com.mojang.blaze3d.platform.NativeImage(n,n,false);
                for(int x=0;x<n;x++)for(int y=0;y<n;y++)data.setPixel(x,y,source.getRGB(x,y));
                manager().register(id,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",data));
                glints.add(id.toString());
                continue;
            }
            int[] palette={0x4376ff,0xff253a,0xffef55,0xff932d,0xffc33a,0x55ff66,0xbbff35,0x00ffe3,0x62ffc9,
                0x829aff,0x40d8ff,0xc658ff,0xff0066,0xff65cd,0x6841ee,0xe839ff,0xffffff,0x96edff,0xc7acff,
                0xffc5da,0xcbccdd,0xffe8b5,0x31439a,0xc27e46,0x9e1644,0x259648,0xc7ff57,0xd5ff00,0xff3f35,
                0xffffff,0xffae88,0x2def8d,0x81d8ff,0xe3b7ff,0x3cd8bd,0xaf67ff,0x849cb5,0xff31b8,0xce2357,
                0xd7b775,0x54fcd2,0x3650ff,0xb6f17b,0xff7977};
            var img=new com.mojang.blaze3d.platform.NativeImage(128,128,false);
            int color=index<15?TextureScreen.tones[index]:palette[index-15];
            for(int x=0;x<128;x++)for(int y=0;y<128;y++){
                double wave=Math.pow(.5+.5*Math.cos((x+y*2)*Math.PI/64),5);
                double l=index<15?.15+.74*wave:((x+y)%16<3||(x-y&15)<3?.84:.19+.3*wave);
                if(index==44)color=java.awt.Color.HSBtoRGB(x/128f,.75f,1);
                img.setPixel(x,y,Relief.shade(color,l));
            }
            manager().register(id,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",img));
            glints.add(id.toString());
        }
    }
}
