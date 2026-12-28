package local.textures;

import net.minecraft.*;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.awt.Color;
import static local.textures.StudioGui.id;

/** Screen-pixel masks for UI surfaces and monochrome symbols. */
final class UiRaster {
    private static final int LIMIT=80, ATLAS=1024;
    private static final int[] left=new int[LIMIT+1], top=new int[LIMIT+1];
    private static final net.minecraft.resources.Identifier corners=id("runtime/corners");
    private static final HashMap<String,Mask> masks=new HashMap<>();
    private static final HashMap<String,Sprite> sprites=new HashMap<>();
    private static final LinkedHashMap<Gradient,Sprite> gradients=new LinkedHashMap<>(16,.75f,true);
    private static int gradientSerial;
    private static boolean ready;

    // Measure coverage of the circle in a physical pixel. Only edge pixels need sampling.
    private static int coverage(double dx,double dy,double radius){
        double distance=Math.hypot(dx,dy);
        if(distance<=radius-.71)return 255;
        if(distance>=radius+.71)return 0;
        int samples=0;
        for(int j=0;j<8;j++)for(int i=0;i<8;i++){
            double x=Math.max(0,dx+(i+.5)/8-.5),y=Math.max(0,dy+(j+.5)/8-.5);
            if(x*x+y*y<=radius*radius)samples++;
        }
        return (samples*255+32)/64;
    }

    // One nine-patch for each physical radius. The transparent edge stores
    // pixel coverage, so circles and outlines stay smooth at any GUI scale.
    private static void prepare(){
        if(ready)return;
        var pixels=new com.mojang.blaze3d.platform.NativeImage(ATLAS,ATLAS,true);
        int x=0,y=0,topRowHeight=0;
        for(int r=LIMIT;r>=0;r--){
            int size=2*r+1;
            if(x+size>ATLAS){y+=topRowHeight;x=0;topRowHeight=0;}
            topRowHeight=Math.max(topRowHeight,size);
            left[r]=x;top[r]=y;
            for(int j=0;j<size;j++)for(int i=0;i<size;i++){
                double dx=Math.max(0,Math.abs(i-r)-.5);
                double dy=Math.max(0,Math.abs(j-r)-.5);
                int alpha=r==0?255:coverage(dx,dy,r);
                pixels.setPixel(x+i,y+j,(alpha<<24)|0xffffff);
            }
            x+=size;
        }
        upload(corners,pixels);
        ready=true;
    }
    private static void upload(net.minecraft.resources.Identifier name,com.mojang.blaze3d.platform.NativeImage pixels){
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(name,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",pixels));
    }
    static void begin(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y){
        var m=g.pose();m.pushMatrix();
        var mat=m;
        mat.set(1/Typeface.screenScale,0,0,1/Typeface.screenScaleY,x/Typeface.screenScale,y/Typeface.screenScaleY);
    }
    static void rect(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,int w,int h,int radius,int color,int inset){
        if(w<=0||h<=0||(color>>>24)==0)return;
        prepare();
        var p=g.pose();
        float kx=p.m00()*Typeface.screenScale,ky=p.m11()*Typeface.screenScaleY;
        float px=p.m20()*Typeface.screenScale+x*kx,py=p.m21()*Typeface.screenScaleY+y*ky;
        int l=Math.round(px)+inset,t=Math.round(py)+inset;
        int width=Math.round(px+w*kx)-l-inset,height=Math.round(py+h*ky)-t-inset;
        if(w==h&&radius*2>=w){
            width=height=Math.max(1,Math.round(w*kx))-2*inset;
            l=Math.round(px+(w*kx-width)*.5f);t=Math.round(py+(h*ky-height)*.5f);
        }
        if(width<=0||height<=0)return;
        int r=Math.clamp(Math.round(radius*kx)-inset,0,Math.min(width,height)/2);
        int mask=Math.min(LIMIT,r);
        begin(g,l,t);
        for(int row=0;row<3;row++){
            int dh=row==1?height-2*r:r;
            if(dh==0)continue;
            int destY=row==0?0:row==1?r:height-r;
            int srcY=top[mask]+(row==0?0:row==1?mask:mask+1);
            for(int col=0;col<3;col++){
                int dw=col==1?width-2*r:r;
                if(dw==0)continue;
                int destX=col==0?0:col==1?r:width-r;
                int srcX=left[mask]+(col==0?0:col==1?mask:mask+1);
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,corners,destX,destY,srcX,srcY,dw,dh,
                    col==1?1:mask,row==1?1:mask,ATLAS,ATLAS,color);
            }
        }
        g.pose().popMatrix();
    }

    private record Mask(int w,int h,int[] alpha){}
    private record Sprite(net.minecraft.resources.Identifier texture,int w,int h){}
    private record Gradient(int w,int h,int radius,int hue,boolean rainbow){}

    private static Sprite rasterGradient(Gradient key){
        var pixels=new com.mojang.blaze3d.platform.NativeImage(key.w,key.h,false);
        for(int y=0;y<key.h;y++)for(int x=0;x<key.w;x++){
            double dx=Math.max(0,key.radius-Math.min(x+.5,key.w-x-.5));
            double dy=Math.max(0,key.radius-Math.min(y+.5,key.h-y-.5));
            int alpha=key.radius==0?255:coverage(dx,dy,key.radius);
            float horizontal=x/(float)Math.max(1,key.w-1);
            int rgb=key.rainbow?Color.HSBtoRGB(horizontal,1,1):
                Color.HSBtoRGB(key.hue/360f,horizontal,1-y/(float)Math.max(1,key.h-1));
            pixels.setPixel(x,y,alpha<<24|rgb&0xffffff);
        }
        var texture=id("runtime/gradient_"+gradientSerial++);
        upload(texture,pixels);
        return new Sprite(texture,key.w,key.h);
    }

    static void gradient(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,int w,int h,int radius,float hue,boolean rainbow){
        var p=g.pose();
        float kx=p.m00()*Typeface.screenScale,ky=p.m11()*Typeface.screenScaleY;
        float px=(p.m20()+x*p.m00())*Typeface.screenScale,py=(p.m21()+y*p.m11())*Typeface.screenScaleY;
        int l=Math.round(px),t=Math.round(py);
        int width=Math.round(px+w*kx)-l,height=Math.round(py+h*ky)-t;
        if(width<=0||height<=0)return;
        int r=Math.clamp(Math.round(radius*kx),0,Math.min(width,height)/2);
        var key=new Gradient(width,height,r,rainbow?0:Math.round(hue*360)%360,rainbow);
        var sprite=gradients.computeIfAbsent(key,UiRaster::rasterGradient);
        var manager=net.minecraft.client.Minecraft.getInstance().getTextureManager();
        while(gradients.size()>12)manager.release(gradients.pollFirstEntry().getValue().texture);
        begin(g,l,t);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,sprite.texture,0,0,0,0,width,height,width,height,width,height,-1);
        g.pose().popMatrix();
    }
    private static java.awt.image.BufferedImage atlas;
    private static Mask source(String name,int index){
        try{
            boolean dock=name.startsWith("dock_");
            String file=dock?name.substring(5)+"_glyph":"icons";
            var src=dock?null:atlas;
            if(src==null){
                try(var in=UiRaster.class.getResourceAsStream("/assets/localtexturestudio/textures/gui/"+file+".png")){
                    src=javax.imageio.ImageIO.read(in);
                }
                if(!dock)atlas=src;
            }
            int size=dock?src.getWidth():192;
            int u=dock?0:index%10*size,v=dock?0:index/10*size;
            int l=size,t=size,r=0,b=0;
            for(int y=0;y<size;y++)for(int x=0;x<size;x++){
                if((src.getRGB(u+x,v+y)>>>24)>24){
                    l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);
                }
            }
            if(r<l||b<t)throw new IllegalStateException("Empty icon "+name);
            int w=r-l+1,h=b-t+1;
            int[] values=src.getRGB(u+l,v+t,w,h,null,0,w);
            for(int i=0;i<values.length;i++)values[i]>>>=24;
            return new Mask(w,h,values);
        }catch(java.io.IOException e){throw new IllegalStateException(name,e);}
    }
    // Integrate source alpha over the exact footprint of each destination pixel.
    private static Sprite raster(String name,int index,int size){
        var src=masks.computeIfAbsent(name,key->source(key,index));
        double scale=(double)size/Math.max(src.w,src.h);
        int w=Math.max(1,(int)Math.round(src.w*scale)),h=Math.max(1,(int)Math.round(src.h*scale));
        double dx=(double)src.w/w,dy=(double)src.h/h;
        var pixels=new com.mojang.blaze3d.platform.NativeImage(w,h,false);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double x0=x*dx,y0=y*dy,x1=Math.min(src.w,(x+1)*dx),y1=Math.min(src.h,(y+1)*dy);
            double a=0;
            for(int j=(int)y0;j<y1;j++)for(int i=(int)x0;i<x1;i++)
                a+=src.alpha[j*src.w+i]*(Math.min(i+1,x1)-Math.max(i,x0))*(Math.min(j+1,y1)-Math.max(j,y0));
            pixels.setPixel(x,y,((int)Math.round(a/(dx*dy))<<24)|0xffffff);
        }
        var texture=id("runtime/ui_"+name+"_"+size);
        upload(texture,pixels);
        return new Sprite(texture,w,h);
    }
    static void symbol(net.minecraft.client.gui.GuiGraphicsExtractor g,String name,int index,int cx,int cy,int side,int color){
        var p=g.pose();
        int size=Math.clamp(Math.round(side*p.m00()*Typeface.screenScale),1,192);
        var sprite=sprites.computeIfAbsent(name+"/"+size,k->raster(name,index,size));
        int x=Math.round((p.m20()+cx*p.m00())*Typeface.screenScale-sprite.w*.5f);
        int y=Math.round((p.m21()+cy*p.m11())*Typeface.screenScaleY-sprite.h*.5f);
        begin(g,x,y);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,sprite.texture,0,0,0,0,sprite.w,sprite.h,sprite.w,sprite.h,sprite.w,sprite.h,color);
        g.pose().popMatrix();
    }
    static void clear(){
        var manager=net.minecraft.client.Minecraft.getInstance().getTextureManager();
        for(var sprite:sprites.values())manager.release(sprite.texture);
        sprites.clear();
        for(var sprite:gradients.values())manager.release(sprite.texture);
        gradients.clear();
        if(ready)manager.release(corners);
        ready=false;atlas=null;masks.clear();
    }
}
