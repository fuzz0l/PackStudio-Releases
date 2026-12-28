package local.textures;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import net.minecraft.*;

// Render text directly at the framebuffer resolution so GUI scaling never resamples glyphs.
final class Typeface {
    static final String[] names={"Inter","Golos","Segoe UI","Bahnschrift","Verdana","Trebuchet MS","Georgia","Consolas","Comic Sans MS"};
    static final HashMap<Integer,Typeface> faces=new HashMap<>();
    static final FontRenderContext context=new FontRenderContext(null,true,true);
    static Typeface get(int index,boolean bold){
        return faces.computeIfAbsent(index*2+(bold?1:0),k->new Typeface(index,bold));
    }
    private final Font face;
    private static int serial;
    private static final FontRenderContext hintedContext=new FontRenderContext(null,true,false);
    private record Key(Typeface face, String text, int pixels){}
    private record Run(net.minecraft.resources.Identifier texture,int width,int height,float centerY,float advance){}
    private static final LinkedHashMap<Key,Run> cache=new LinkedHashMap<>(256,.75f,true);
    static float screenScale=1,screenScaleY=1;
    static void clean(boolean all){
        var manager=net.minecraft.client.Minecraft.getInstance().getTextureManager();
        while(cache.size()>(all?0:512))manager.release(cache.pollFirstEntry().getValue().texture);
    }
    Typeface(int index,boolean bold){
        Font font=new Font(names[index],bold?Font.BOLD:Font.PLAIN,40);
        if(index<2){
            String path=(index==1?"golos":"inter")+(bold?"_bold":"_medium");
            try(var in=Typeface.class.getResourceAsStream("/assets/localtexturestudio/font/"+path+".ttf")){
                font=Font.createFont(Font.TRUETYPE_FONT,in).deriveFont(40f);
            }catch(Exception ignored){}
        }
        face=font;
    }
    float width(String s){return (float)face.getStringBounds(s,context).getWidth();}
    private Run raster(Key key){
        Font font=face.deriveFont((float)key.pixels);
        boolean small=key.pixels<=18;
        var frc=small?hintedContext:context;
        float advance=(float)font.getStringBounds(key.text,frc).getWidth();
        var metrics=font.getLineMetrics(key.text,frc);
        int base=(int)Math.ceil(metrics.getAscent())+4;
        int w=(int)Math.ceil(advance)+8,h=base+(int)Math.ceil(metrics.getDescent())+4;
        var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        var graphics=image.createGraphics();
        graphics.setFont(font);
        graphics.setColor(Color.WHITE);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,small?
            RenderingHints.VALUE_FRACTIONALMETRICS_OFF:RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        graphics.drawString(key.text,4,base);
        graphics.dispose();
        var pixels=new com.mojang.blaze3d.platform.NativeImage(w,h,false);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)pixels.setPixel(x,y,image.getRGB(x,y)|0xffffff);
        var id=StudioGui.id("runtime/text_"+serial++);
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",pixels));
        return new Run(id,w,h,base-(metrics.getAscent()-metrics.getDescent())/2,advance);
    }
    void draw(net.minecraft.client.gui.GuiGraphicsExtractor g,String s,int x,int y,float px,int color,boolean center,int limit){
        if(s.isEmpty()||limit<=0)return;
        var stack=g.pose();
        var matrix=stack;
        float k=matrix.m00()*screenScale;
        if(k<.05f)return;
        float em=Math.min(px,40f*limit/Math.max(1,width(s)));
        int pixels=Math.clamp(Math.round(em*k),4,128);
        var run=cache.computeIfAbsent(new Key(this,s,pixels),this::raster);
        while(pixels>4&&run.advance>limit*k+1){
            pixels--;
            run=cache.computeIfAbsent(new Key(this,s,pixels),this::raster);
        }
        float left=(matrix.m20()+matrix.m00()*x)*screenScale-4-(center?run.advance/2:0);
        float top=(matrix.m21()+matrix.m11()*y)*screenScaleY-run.centerY;
        stack.pushMatrix();
        var dest=stack;
        dest.set(1/screenScale,0,0,1/screenScaleY,Math.round(left)/screenScale,Math.round(top)/screenScaleY);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,run.texture,0,0,0,0,run.width,run.height,run.width,run.height,run.width,run.height,color);
        stack.popMatrix();
    }
}

