package local.textures;

import java.util.*;
import net.minecraft.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Relief {
    private static final LinkedHashMap<Variant,Relief> cache=new LinkedHashMap<>(128,.75f,true);
    private static int serial;
    static Relief of(Variant key){return cache.computeIfAbsent(key,Relief::new);}
    static void trim(int limit){
        var manager=net.minecraft.client.Minecraft.getInstance().getTextureManager();
        while(cache.size()>limit){
            var relief=cache.pollFirstEntry().getValue();
            for(var id:relief.faces)manager.release(id);
            for(var id:relief.cards.values())manager.release(id);
        }
    }
    static void clear(){trim(0);Variant.clear();}
    private record Wall(int i,int j,int normal,int rgb){}
    private final ArrayList<Wall> walls=new ArrayList<>();
    private final ArrayList<net.minecraft.resources.Identifier> faces=new ArrayList<>();
    private final LinkedHashMap<Integer,net.minecraft.resources.Identifier> cards=new LinkedHashMap<>(4,.75f,true);
    private final int[][] pixels;
    private final int n;
    private final boolean sword;
    private static boolean solid(int[][] pixels,int x,int y){
        return x>=0&&y>=0&&x<pixels.length&&y<pixels.length&&(pixels[x][y]>>>24)>64;
    }
    private void upload(int[][] data,boolean reverse){
        var tex=new com.mojang.blaze3d.platform.NativeImage(n,n,false);
        for(int i=0;i<n;i++)for(int j=0;j<n;j++)
            tex.setPixel(i,j,data[reverse?n-1-i:i][j]);
        var id=StudioGui.id("runtime/face_"+serial++);
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",tex));
        faces.add(id);
    }
    private Relief(Variant model){
        sword=model.item().endsWith("_sword");
        pixels=model.pixels(0);
        n=pixels.length;
        if(n==0)return;
        if(model.cube()){
            for(int i=0;i<6;i++)upload(model.pixels(i),false);
            return;
        }
        for(int i=0;i<n;i++)for(int j=0;j<n;j++)if(solid(pixels,i,j)){
            int col=pixels[i][j];
            if(!solid(pixels,i-1,j))walls.add(new Wall(i,j,0,col));
            if(!solid(pixels,i+1,j))walls.add(new Wall(i+1,j,1,col));
            if(!solid(pixels,i,j-1))walls.add(new Wall(i,j,2,col));
            if(!solid(pixels,i,j+1))walls.add(new Wall(i,j+1,3,col));
        }
        if(!walls.isEmpty()){upload(pixels,false);upload(pixels,true);}
    }
    static int shade(int rgb,double light){
        int c=0xff000000;
        for(int shift=0;shift<=16;shift+=8)c|=Math.min(255,(int)(((rgb>>shift)&255)*light))<<shift;
        return c;
    }
    // Sample the area of each screen pixel in the original texture. Only pixels that cross
    // texel boundaries are blended, so large pixel-art details retain their original colors.
    private net.minecraft.resources.Identifier rasterCard(int side){
        var image=new com.mojang.blaze3d.platform.NativeImage(side,side,false);
        double step=n/(double)side;
        for(int y=0;y<side;y++)for(int x=0;x<side;x++){
            double x0=x*step,y0=y*step,x1=Math.min(n,(x+1)*step),y1=Math.min(n,(y+1)*step);
            double alpha=0,red=0,green=0,blue=0;
            for(int j=(int)y0;j<y1;j++)for(int i=(int)x0;i<x1;i++){
                double area=(Math.min(i+1,x1)-Math.max(i,x0))*(Math.min(j+1,y1)-Math.max(j,y0));
                int color=pixels[i][j];
                double weight=area*(color>>>24);
                alpha+=weight;
                red+=weight*(color>>16&255);
                green+=weight*(color>>8&255);
                blue+=weight*(color&255);
            }
            if(alpha>0){
                int opacity=Math.clamp((int)Math.round(alpha/(step*step)),0,255);
                image.setPixel(x,y,opacity<<24|(int)Math.round(red/alpha)<<16|
                    (int)Math.round(green/alpha)<<8|(int)Math.round(blue/alpha));
            }else image.setPixel(x,y,0);
        }
        var texture=StudioGui.id("runtime/card_"+serial++);
        net.minecraft.client.Minecraft.getInstance().getTextureManager().register(texture,new net.minecraft.client.renderer.texture.DynamicTexture(()->"Re-PackStudio",image));
        return texture;
    }
    boolean card(net.minecraft.client.gui.GuiGraphicsExtractor g,int cx,int cy,int side){
        if(faces.isEmpty())return false;
        if(faces.size()==6)return draw(g,cx,cy,side,new Quaternionf());
        var p=g.pose();
        int size=Math.clamp(Math.round(side*p.m00()*Typeface.screenScale),1,512);
        var texture=cards.computeIfAbsent(size,this::rasterCard);
        var manager=net.minecraft.client.Minecraft.getInstance().getTextureManager();
        while(cards.size()>12)manager.release(cards.pollFirstEntry().getValue());
        int left=Math.round((p.m20()+cx*p.m00())*Typeface.screenScale-size*.5f);
        int top=Math.round((p.m21()+cy*p.m11())*Typeface.screenScaleY-size*.5f);
        UiRaster.begin(g,left,top);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,texture,0,0,0,0,size,size,size,size,size,size,-1);
        g.pose().popMatrix();
        return true;
    }
    static void project(org.joml.Matrix3x2f m,Quaternionf q){
        var r=new org.joml.Matrix3f().rotation(q);
        m.mul(new org.joml.Matrix3x2f(r.m00(),r.m01(),r.m10(),r.m11(),0,0));
    }
    private void face(net.minecraft.client.gui.GuiGraphicsExtractor g,int i,double light){
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,faces.get(i),-n/2,-n/2,0,0,n,n,n,n,n,n,shade(-1,light));
    }
    private void cube(net.minecraft.client.gui.GuiGraphicsExtractor g,Quaternionf rotation,float unit){
        var m=g.pose();
        m.scale(unit,unit);
        var orientation=new Quaternionf(rotation).rotateX(-.43f).rotateY(-.74f);
        for(int i=0;i<6;i++){
            var q=new Quaternionf(orientation);
            if(i<4)q.rotateY(i*(float)Math.PI/2);
            else q.rotateX((i==4?1:-1)*(float)Math.PI/2);
            var normal=q.transform(new Vector3f(0,0,1));
            if(normal.z<=0)continue;
            m.pushMatrix();m.translate(normal.x*n*.5f,normal.y*n*.5f);Relief.project(m,q);
            face(g,i,Math.clamp(.79-.21*normal.y-.14*normal.x,.55,1.));
            m.popMatrix();
        }
    }
    boolean draw(net.minecraft.client.gui.GuiGraphicsExtractor g,int cx,int cy,int side,Quaternionf rotation){
        if(faces.isEmpty())return false;
        var m=g.pose();m.pushMatrix();m.translate(cx,cy);
        if(faces.size()==6){
            cube(g,rotation,side*.62f/n);
            m.popMatrix();return true;
        }
        float half=n*(sword?.015625f:.055f);
        Relief.project(m,rotation);
        m.scale((float)side/n,(float)side/n);
        var normal=rotation.transformInverse(new Vector3f(0,0,1));
        for(var wall:walls){
            int dir=wall.normal;
            float facing=switch(dir){case 0->-normal.x;case 1->normal.x;case 2->-normal.y;default->normal.y;};
            if(facing<=0)continue;
            m.pushMatrix();m.translate(wall.i-n/2,wall.j-n/2);
            if(dir<2){
                Relief.project(m,new Quaternionf().rotateY((dir==0?-1:1)*(float)Math.PI/2));
                m.scale(half,1);
                g.fill(-1,0,1,1,shade(wall.rgb,.49+.34*facing));
            }else{
                Relief.project(m,new Quaternionf().rotateX((dir==2?1:-1)*(float)Math.PI/2));
                m.scale(1,half);
                g.fill(0,-1,1,1,shade(wall.rgb,(dir==2?.85:.43)+.24*facing));
            }
            m.popMatrix();
        }
        m.translate(0,0);
        if(normal.z<0)Relief.project(m,new Quaternionf().rotateY((float)Math.PI));
        face(g,normal.z<0?1:0,.72+.28*Math.abs(normal.z));
        m.popMatrix();
        return true;
    }
}
