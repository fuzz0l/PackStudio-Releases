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
        var manager=class_310.method_1551().method_1531();
        while(cache.size()>limit){
            var relief=cache.pollFirstEntry().getValue();
            for(var id:relief.faces)manager.method_4615(id);
            for(var id:relief.cards.values())manager.method_4615(id);
        }
    }
    static void clear(){trim(0);Variant.clear();}
    private record Wall(int i,int j,int normal,int rgb){}
    private final ArrayList<Wall> walls=new ArrayList<>();
    private final ArrayList<class_2960> faces=new ArrayList<>();
    private final LinkedHashMap<Integer,class_2960> cards=new LinkedHashMap<>(4,.75f,true);
    private final int[][] pixels;
    private final int n;
    private final boolean sword;
    private static boolean solid(int[][] pixels,int x,int y){
        return x>=0&&y>=0&&x<pixels.length&&y<pixels.length&&(pixels[x][y]>>>24)>64;
    }
    private void upload(int[][] data,boolean reverse){
        var tex=new class_1011(n,n,false);
        for(int i=0;i<n;i++)for(int j=0;j<n;j++)
            tex.method_61941(i,j,data[reverse?n-1-i:i][j]);
        var id=StudioGui.id("runtime/face_"+serial++);
        class_310.method_1551().method_1531().method_4616(id,new class_1043(tex));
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
    private class_2960 rasterCard(int side){
        var image=new class_1011(side,side,false);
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
                image.method_61941(x,y,opacity<<24|(int)Math.round(red/alpha)<<16|
                    (int)Math.round(green/alpha)<<8|(int)Math.round(blue/alpha));
            }else image.method_61941(x,y,0);
        }
        var texture=StudioGui.id("runtime/card_"+serial++);
        class_310.method_1551().method_1531().method_4616(texture,new class_1043(image));
        return texture;
    }
    boolean card(class_332 g,int cx,int cy,int side){
        if(faces.isEmpty())return false;
        if(faces.size()==6)return draw(g,cx,cy,side,new Quaternionf());
        var p=g.method_51448().method_23760().method_23761();
        int size=Math.clamp(Math.round(side*p.m00()*Typeface.screenScale),1,512);
        var texture=cards.computeIfAbsent(size,this::rasterCard);
        var manager=class_310.method_1551().method_1531();
        while(cards.size()>3)manager.method_4615(cards.pollFirstEntry().getValue());
        int left=Math.round((p.m30()+cx*p.m00())*Typeface.screenScale-size*.5f);
        int top=Math.round((p.m31()+cy*p.m11())*Typeface.screenScaleY-size*.5f);
        UiRaster.begin(g,left,top);
        g.method_25293(class_1921::method_62277,texture,0,0,0,0,size,size,size,size,size,size,-1);
        g.method_51448().method_22909();
        return true;
    }
    private void face(class_332 g,int i,double light){
        g.method_25293(class_1921::method_62277,faces.get(i),-n/2,-n/2,0,0,n,n,n,n,n,n,shade(-1,light));
    }
    private void cube(class_332 g,Quaternionf rotation,float unit){
        var m=g.method_51448();
        m.method_22905(unit,unit,unit);
        var orientation=new Quaternionf(rotation).rotateX(-.43f).rotateY(-.74f);
        for(int i=0;i<6;i++){
            var q=new Quaternionf(orientation);
            if(i<4)q.rotateY(i*(float)Math.PI/2);
            else q.rotateX((i==4?1:-1)*(float)Math.PI/2);
            var normal=q.transform(new Vector3f(0,0,1));
            if(normal.z<=0)continue;
            m.method_22903();m.method_22907(q);m.method_46416(0,0,n*.5f);
            face(g,i,Math.clamp(.79-.21*normal.y-.14*normal.x,.55,1.));
            m.method_22909();
        }
    }
    boolean draw(class_332 g,int cx,int cy,int side,Quaternionf rotation){
        if(faces.isEmpty())return false;
        var m=g.method_51448();m.method_22903();m.method_46416(cx,cy,160);
        if(faces.size()==6){
            cube(g,rotation,side*.62f/n);
            m.method_22909();return true;
        }
        float half=n*(sword?.015625f:.055f);
        m.method_22907(rotation);
        m.method_22905((float)side/n,(float)side/n,(float)side/n);
        var normal=rotation.transformInverse(new Vector3f(0,0,1));
        for(var wall:walls){
            int dir=wall.normal;
            float facing=switch(dir){case 0->-normal.x;case 1->normal.x;case 2->-normal.y;default->normal.y;};
            if(facing<=0)continue;
            m.method_22903();m.method_46416(wall.i-n/2,wall.j-n/2,0);
            if(dir<2){
                m.method_22907(new Quaternionf().rotateY((dir==0?-1:1)*(float)Math.PI/2));
                m.method_22905(half,1,1);
                g.method_25294(-1,0,1,1,shade(wall.rgb,.49+.34*facing));
            }else{
                m.method_22907(new Quaternionf().rotateX((dir==2?1:-1)*(float)Math.PI/2));
                m.method_22905(1,half,1);
                g.method_25294(0,-1,1,1,shade(wall.rgb,(dir==2?.85:.43)+.24*facing));
            }
            m.method_22909();
        }
        m.method_46416(0,0,Math.copySign(half,normal.z));
        if(normal.z<0)m.method_22907(new Quaternionf().rotateY((float)Math.PI));
        face(g,normal.z<0?1:0,.72+.28*Math.abs(normal.z));
        m.method_22909();
        return true;
    }
}
