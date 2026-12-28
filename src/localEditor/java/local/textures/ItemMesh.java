package local.textures;

import java.util.ArrayList;
import net.minecraft.*;

// One texture per active item, shared by GUI, hand, item frames and dropped stacks.
// The base model keeps Minecraft's display transforms and handedness.
final class ItemMesh implements class_10515<ItemMesh>,AutoCloseable {
    private final class_2960 texture;
    private final ArrayList<Wall> sides=new ArrayList<>();
    private final boolean sword;
    private final float front,back;
    private final int color;
    private record Wall(float x,float y,float endX,float endY,float u,float v,float nx,float ny){}
    private final int frames;
    ItemMesh(String key,Variant variant,int alpha){
        int[][] data=variant.pixels(0);
        // Transparent items use a separate mesh. Keep its UVs on the animated frame.
        var pack=variant.imported();
        boolean animated=pack!=null&&pack.type().equals("prism");
        frames=animated?Cergif.image("textures/"+pack.extra()+".png").getHeight()/data.length:1;
        int n=data.length;
        color=((100-alpha)*255/100<<24)|0xffffff;
        sword=key.endsWith("_sword");
        float half=key.equals("shield")?.03125f:Math.clamp(.75f/n,.0125f,.025f);
        front=.5f+half;back=.5f-half;
        var pixels=frames==1?new class_1011(n,n,false):null;
        for(int x=0;x<n;x++)for(int y=0;y<n;y++){
            if(pixels!=null)pixels.method_61941(x,y,data[x][y]);
            if(!solid(data,x,y))continue;
            float x0=x/(float)n,x1=(x+1)/(float)n,y1=1-y/(float)n,y0=1-(y+1)/(float)n;
            int sx=x,sy=y;
            if(!solid(data,x-1,y)&&solid(data,x+1,y))sx++;
            else if(!solid(data,x+1,y)&&solid(data,x-1,y))sx--;
            if(!solid(data,x,y-1)&&solid(data,sx,y+1))sy++;
            else if(!solid(data,x,y+1)&&solid(data,sx,y-1))sy--;
            float u=(sx+.5f)/n,v=(sy+.5f)/n;
            if(!solid(data,x-1,y))sides.add(new Wall(x0,y1,x0,y0,u,v,-1,0));
            if(!solid(data,x+1,y))sides.add(new Wall(x1,y0,x1,y1,u,v,1,0));
            if(!solid(data,x,y-1))sides.add(new Wall(x1,y1,x0,y1,u,v,0,1));
            if(!solid(data,x,y+1))sides.add(new Wall(x0,y0,x1,y0,u,v,0,-1));
        }
        texture=frames==1?StudioGui.id("live/item/"+key):Cergif.id("textures/"+pack.extra()+".png");
        if(pixels!=null)class_310.method_1551().method_1531().method_4616(texture,new class_1043(pixels));
    }
    private static boolean solid(int[][] data,int x,int y){
        return x>=0&&y>=0&&x<data.length&&y<data.length&&(data[x][y]>>>24)>92;
    }
    public void close(){if(frames==1)class_310.method_1551().method_1531().method_4615(texture);}
    @Override public ItemMesh method_65695(class_1799 stack){return this;}
    private record Batch(class_4588 buffer,class_4587.class_4665 pose,int color,int overlay,int light,int frame,int frames){
        void vertex(float x,float y,float z,float u,float v,float nx,float ny,float nz){
            buffer.method_56824(pose,x,y,z).method_39415(color).method_22913(u,(frame+v)/frames)
                .method_22922(overlay).method_60803(light).method_60831(pose,nx,ny,nz);
        }
    }
    @Override public void method_65694(ItemMesh data,class_811 mode,class_4587 matrices,class_4597 consumers,int light,int overlay,boolean glint){
        if((color>>>24)==0)return;
        // Work in vanilla model space. The grip stays fixed through camera bob and swings.
        if(mode.method_29998()){
            float scale=sword?.82f:.89f;
            float pivot=sword?.17f:.5f;
            matrices.method_46416(pivot*(1-scale),pivot*(1-scale),.5f*(1-scale));
            matrices.method_22905(scale,scale,scale);
        }
        var buffer=class_918.method_23181(consumers,class_1921.method_29379(texture),true,glint);
        var b=new Batch(buffer,matrices.method_23760(),color,overlay,light,(int)(System.currentTimeMillis()/150%frames),frames);
        b.vertex(0,0,front,0,1,0,0,1);
        b.vertex(1,0,front,1,1,0,0,1);
        b.vertex(1,1,front,1,0,0,0,1);
        b.vertex(0,1,front,0,0,0,0,1);
        b.vertex(1,0,back,1,1,0,0,-1);
        b.vertex(0,0,back,0,1,0,0,-1);
        b.vertex(0,1,back,0,0,0,0,-1);
        b.vertex(1,1,back,1,0,0,0,-1);
        if(mode==class_811.field_4317)return;
        for(var s:sides){
            b.vertex(s.x,s.y,back,s.u,s.v,s.nx,s.ny,0);
            b.vertex(s.endX,s.endY,back,s.u,s.v,s.nx,s.ny,0);
            b.vertex(s.endX,s.endY,front,s.u,s.v,s.nx,s.ny,0);
            b.vertex(s.x,s.y,front,s.u,s.v,s.nx,s.ny,0);
        }
    }
}
