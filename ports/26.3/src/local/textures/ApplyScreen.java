package local.textures;

import net.minecraft.*;
import static local.textures.TextureScreen.*;
import static local.textures.StudioGui.rounded;

final class ApplyScreen extends net.minecraft.client.gui.screens.Screen {
    final net.minecraft.client.gui.screens.Screen back;
    final String name;
    private long start;
    private boolean applied;
    private final java.util.function.BooleanSupplier action;
    private boolean failed;
    private static final double END=1.84;
    ApplyScreen(net.minecraft.client.gui.screens.Screen back,String name,java.util.function.BooleanSupplier action){
        super(net.minecraft.network.chat.Component.literal("Re-PackStudio"));
        this.back=back;this.name=name;this.action=action;
    }
    private double time(){return (System.nanoTime()-start)*1e-9;}
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float d){}
    @Override public void tick(){
        if(start==0)return;
        if(!applied&&time()>.38){
            applied=true;
            failed=!action.getAsBoolean();
        }
        if(applied&&time()>(failed?3:END))minecraft.gui.setScreen(back);
    }
    static void glow(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,int size,int rgb,int a){
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,StudioGui.id("textures/gui/glow.png"),x-size/2,y-size/2,0,0,
            size,size,256,256,256,256,(a<<24)|(rgb&0xffffff));
    }
    static void logo(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float factor){
        var m=g.pose();m.pushMatrix();m.translate(x,y);
        m.scale(factor,factor);m.translate(-159,-79);Brand.draw(g,accent);m.popMatrix();
    }
    static void text(net.minecraft.client.gui.GuiGraphicsExtractor g,String s,int x,int y,int px,int color,boolean center,boolean bold,int limit){
        Typeface.get(TextureScreen.font,bold||flags[6]).draw(g,s,x,y,px*size/100f,color,center,limit);
    }
    static void toast(net.minecraft.client.gui.GuiGraphicsExtractor g,String title,String subtitle,double t){
        int y=(int)(-108*Math.pow(1-Math.clamp(t/.2,0,1),3));
        rounded(g,-225,y,450,98,Math.min(32,round+4),bg&0xffffff|0xeb000000);
        glow(g,-175,y+46,92,accent,130);logo(g,-175,y+46,.5f);
        text(g,title,-130,y+30,22,ink,false,true,328);
        text(g,subtitle,-130,y+58,19,mix(ink,bg,.31),false,false,328);
        rounded(g,-130,y+81,329,5,3,mix(card,ink,.12));
        rounded(g,-130+(int)(115*(1-Math.cos(t*7))),y+81,99,5,3,accent);
    }
    @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int mx,int my,float delta){
        if(start==0)start=System.nanoTime();
        draw(g,time());
    }
    void draw(net.minecraft.client.gui.GuiGraphicsExtractor g,double t){
        var win=minecraft.getWindow();
        Typeface.screenScale=win.getWidth()/(float)width;
        Typeface.screenScaleY=win.getHeight()/(float)height;
        float k=Math.min(width/1440f,height/900f);
        var m=g.pose();
        if(t<.6){
            if(minecraft.level==null)super.extractBackground(g,0,0,0);
            m.pushMatrix();m.translate(width*.5f,height*.025f);m.scale(k,k);
            toast(g,"Применяем «"+name+"»",applied?"Обновляем отображение…":"Подготавливаем ресурсы…",t);
            m.popMatrix();
            if(t<.55)return;
        }
        g.fill(0,0,width,height,mix(bg,0xff000000,theme==9?.04:.19));
        m.pushMatrix();m.translate(width*.5f,height*.5f);m.scale(k,k);
        int muted=mix(ink,bg,.35);
        glow(g,0,0,800,accent,104+(int)(16*Math.sin(5*t)));
        for(int i=0;i<27;i++){
            int u=(int)(Math.sin(i*37.71)*width*.49/k+9*Math.sin(i+t*2));
            int v=(int)((i*137.1+1000-52*t)%1000-500);
            int r=1+i%3;
            rounded(g,u,v,r*2,r*2,r,(i%3==0?ink:accent)&0xffffff|(int)(69+53*Math.sin(i+t*3))<<24);
        }
        logo(g,0,-53,(float)(1.63+.04*Math.sin(t*5)));
        text(g,"t.me/fuzzcl",0,41,33,ink,true,true,490);
        text(g,failed?"Не удалось сохранить настройки":"Применяем скин"+".".repeat(1+(int)(t*4)%3),0,84,21,accent,true,false,520);
        text(g,minecraft.level==null?"Возвращаемся в меню":"Возвращаемся в мир",0,112,17,muted,true,false,500);
        double f=Math.clamp((t-.55)/1.16,0,1);
        int pct=failed?0:(int)Math.round(100*(1-Math.pow(1-f,2.1)));
        int w=560*pct/100;
        rounded(g,-280,147,560,16,8,mix(card,ink,.16));
        if(w>0){
            rounded(g,-280,147,w,16,8,accent);
            int stripe=Math.min(w,90);
            rounded(g,-280+(int)((w-stripe)*(.5+.5*Math.sin(t*6))),150,stripe,10,5,0x65ffffff);
            glow(g,w-280,155,68,accent,255);
            rounded(g,w-285,150,10,10,5,0xfffefafa);
        }
        text(g,pct+"%",0,181,17,muted,true,false,130);
        m.popMatrix();
    }
}
