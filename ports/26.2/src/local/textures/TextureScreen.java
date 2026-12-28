package local.textures;

import net.minecraft.*;
import java.util.ArrayList;
import java.awt.Color;
import static local.textures.StudioGui.*;

public final class TextureScreen extends net.minecraft.client.gui.screens.Screen {
    static final String[] cats="Оружие,Броня,Глинт,Еда,Прочее,Талисманы,Блоки,Вода,Звуки,Зелья,Инвентарь,Небо,Огонь,Партикл,Свечение,Сытость,ХотБар,БоссБар,Прицел,Шрифты".split(",");
    static final String[] items=Catalog.items;
    static final String[] misc={"Божья аура","Дезориентация","Заряд ветра","Кристалл Энда","Пласт","Пузырёк опыта","Сердце моря","Снежок","Стан","Трапка","Взрывная трапка","Трапка ХВ","Фейерверк","Эндер-жемчуг","Явная пыль"};
    static final String[] armorParts=Catalog.armorParts;
    static final String[] pages="Стили,Цвета,Форма,Прозрачность,Текст,Поведение,Управление".split(",");
    static final String[] themes="Графит,Полночь,Чёрный,Стекло,Лес,Сакура,Закат,Фиолет,Пиксель,Светлая,Кофе,Неон".split(",");
    static final int[] accents={0xff922b,0x809cff,0xffffff,0x94d8ff,0x97e17c,0xf5a4c2,0xff9958,0xb58aff,0xffd45c,0x406cff,0xdaaa79,0x23eaca};
    static final int[] backgrounds={0x131417,0x121728,0,0x304355,0x121a16,0x241921,0x271817,0x191529,0x202023,0xeeeef1,0x251d19,0x10191b};
    final net.minecraft.client.gui.screens.Screen previous;
    net.minecraft.client.gui.GuiGraphicsExtractor g;
    // Visual order only. Saved selections and custom_model_data use the original indices.
    private static final int[] talismanOrder={0,1,7,3,6,2,5,4,8};
    int mx,my,cat,sub,mat,scroll,offset,page,mode,layer,edit;
    float scale;
    float displayedZoom=zoom,displayedRadius=round,displayedShadow=shadow;
    int paintedAccent=accent,paintedBg=bg,paintedCard=card,paintedInk=ink;
    boolean quick;
    float yaw,pitch,goalYaw,goalPitch;
    boolean inspecting;
    int previewBottom;
    long lastDouble;
    final java.util.HashMap<String,Float> motions=new java.util.HashMap<>();
    float motion(String key,float target){
        float before=motions.getOrDefault(key,target);
        float next=flags[5]?before+(target-before)*ease:target;
        if(Math.abs(target-next)<.005f)next=target;
        motions.put(key,next);
        return next;
    }
    float fade(String key,boolean active){
        motions.putIfAbsent(key,0f);
        return motion(key,active?1:0);
    }
    int blendTo(int source,int target){
        if(!flags[5]||source==target)return target;
        int result=0xff000000;
        for(int shift=0;shift<24;shift+=8){
            int from=(source>>shift)&255,to=(target>>shift)&255;
            int change=(int)Math.ceil(Math.abs(to-from)*ease);
            result|=(from+Integer.signum(to-from)*change)<<shift;
        }
        return result;
    }
    static final int[] quickChoices={2,5,3,8,4,10,0};
    private static final String[] soundTabs={"Обычные удары","Снесение тотема"};
    static final String[] tools={"Мечи","Кирки","Топоры","Лопаты","Мотыги","Булавы","Арбалеты","Луки","Трезубцы","Удочки","Щиты"};
    void quickMenu(){
        boolean over=hit(1126,22,40,46,()->quick=!quick);
        float opened=fade("quick",quick);
        float hover=fade("dots",over||quick);
        int[] dots={0xffad6eb6,0xff649bb0,0xffb3a959,0xff69a57c};
        for(int i=0;i<4;i++){
            int d=8+Math.round(hover),gap=11+Math.round(hover*2);
            rounded(g,1146-(gap+d)/2+i%2*gap,45-(gap+d)/2+i/2*gap,d,d,(d+1)/2,dots[i]);
        }
        if(opened<.01)return;
        var m=g.pose();m.pushMatrix();m.translate(0,-10*(1-opened));
        int panel=mix(card,ink,.105);
        box(895,74,269,48,20,(panel&0xffffff)|(Math.round(opened*247)<<24));
        if(quick)hit(895,74,269,48,()->{});
        for(int i=0;i<quickChoices.length;i++){
            int k=quickChoices[i],x=920+i*36;
            boolean hot=quick&&hit(x-17,75,35,46,()->{preset(k);quick=false;});
            float h=fade("preset"+i,hot);
            int r=Math.round((12+h*3)*opened);
            if(r<1)continue;
            int c=0xff000000|accents[k];
            if(theme==k||hot)rounded(g,x-r-2,96-r-2,r*2+4,r*2+4,r+2,mix(card,c,.58));
            rounded(g,x-r,96-r,2*r,2*r,r,mix(0xff17171b,c,.55));
            rounded(g,x-r+3,96-r+1,2*r-6,Math.max(1,r/3),r/4,c);
        }
        m.popMatrix();
    }
    boolean searching,binding,hex;
    String query="",buffer="",notice="";
    long until,changed=System.currentTimeMillis(),transition=changed,lastFrame=System.nanoTime();
    float smoothSide,smoothGrid,ease;
    final float[] switches=new float[flags.length];
    int previousView=-1;
    static int theme,round=18,opacity=100,size=105,zoom=100;
    static int accent=0xffff922b,bg=0xff131417,card=0xff18191c,ink=0xffd0d0d4;
    static final int MENU_SOUNDS=7, LIVE_LIGHT=8, AUTO_ROTATE=9, TOOLTIPS=10;
    static boolean[] flags={true,true,false,true,true,true,false,true,true,false,true};
    static int highlight=100,cardGlow;
    int behaviorScroll;
    boolean clippingOptions;
    float elapsed,spin;
    String sound;
    int[] pigments={0xffd8d8e0,0xff856643,0xff39303b};
    int alpha,example=60;
    String selected;
    final int[] subs=new int[20],mats=new int[20];
    static final java.util.Map<String,Skin> savedDrafts=new java.util.LinkedHashMap<>();
    final java.util.Map<String,Skin> drafts=savedDrafts;
    static String[] slots=new String[4];
    static int savedMode,savedPage,savedCat,savedScroll,savedBehaviorScroll,savedLayer,savedEdit,savedSample,savedLight=40;
    static String savedQuery="";
    static boolean savedApplyGroup;
    static final int[] savedSubs=new int[20],savedMats=new int[20];
    static final java.util.Map<String,Integer> savedOffsets=new java.util.HashMap<>();
    boolean applyGroup;
    record Target(int x,int y,int w,int h,Runnable fn,boolean blocksWheel){}
    final ArrayList<Target> hits=new ArrayList<>();
    Runnable drag;
    int draggingBar;
    private record ScrollBar(int id,int x,int y,int length,int size,int max,int top,
                             java.util.function.Consumer<Float> change){
        boolean contains(int mx,int my){
            return mx>=x-10&&mx<x+17&&my>=y&&my<y+length;
        }
    }
    private final ArrayList<ScrollBar> scrollBars=new ArrayList<>();
    void scrollBar(int id,int x,int y,int length,int size,int max,float pos,java.util.function.Consumer<Float> change){
        if(max<=0)return;
        int thumb=Math.min(length,Math.max(24,size)),travel=length-thumb;
        if(travel<=0)return;
        int top=y+Math.round(Math.clamp(pos/max,0f,1f)*travel);
        var bar=new ScrollBar(id,x,y,length,thumb,max,top,change);
        scrollBars.add(bar);
        boolean over=bar.contains(mx,my);
        box(x,y,6,length,3,mix(card,ink,.055));
        box(x,top,6,thumb,3,draggingBar==id?accent:mix(card,ink,over?.48:.24));
    }
    private boolean beginScroll(){
        for(var bar:scrollBars){
            if(!bar.contains(mx,my))continue;
            int grab=my>=bar.top&&my<bar.top+bar.size?my-bar.top:bar.size/2;
            draggingBar=bar.id;
            drag=()->bar.change.accept(Math.clamp((my-bar.y-grab)*(float)bar.max/(bar.length-bar.size),0f,(float)bar.max));
            drag.run();
            return true;
        }
        return false;
    }
    TextureScreen(net.minecraft.client.gui.screens.Screen prev){
        super(net.minecraft.network.chat.Component.literal("Re-PackStudio"));
        previous=prev;
        restoreGuiState();
        MenuSound.ui("pop");
    }
    public void onClose(){minecraft.gui.setScreen(previous);}
    public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor c,int x,int y,float d){}
    void box(int x,int y,int w,int h,int r,int col){rounded(g,x,y,w,h,Math.round(r*displayedRadius/18),col);}
    void label(String s,int x,int y,int px,int color,boolean center,boolean bold,int limit){
        Typeface.get(TextureScreen.font,bold||flags[6]).draw(g,s,x,y,px*size/100f,color,center,limit);
    }
    void txt(String s,int x,int y){label(s,x,y,22,ink,false,false,280);}
    void mid(String s,int x,int y,int w,int col){label(s,x+w/2,y,22,col,true,false,w-10);}
    boolean hit(int x,int y,int w,int h,Runnable fn){
        return hit(x,y,w,h,fn,false);
    }
    boolean hit(int x,int y,int w,int h,Runnable fn,boolean blocksWheel){
        if(clippingOptions){
            int end=Math.min(844,y+h);
            y=Math.max(82,y);
            h=end-y;
            if(h<=0)return false;
        }
        hits.add(new Target(x,y,w,h,fn,blocksWheel));
        return inside(mx,my,x,y,w,h);
    }
    void btn(String s,int x,int y,int w,int h,boolean on,Runnable fn){
        boolean over=hit(x,y,w,h,fn);
        String key="btn"+mode+"/"+page+"/"+x+"/"+(mode!=2&&h==40?0:y);
        float hover=fade(key,over),active=fade(key+"selected",on);
        box(x,y,w,h,16,mix(mix(card,ink,.08*hover),accent,.14*active));
        mid(s,x,y+h/2-Math.round(hover*2),w,mix(ink,accent,active));
    }
    static int mix(int a,int b,double t){
        int c=0xff000000;
        for(int i=0;i<24;i+=8)c|=(int)(((a>>i)&255)*(1-t)+((b>>i)&255)*t)<<i;
        return c;
    }
    static final String[] talismans={"Крушитель","Каратель","Демон","Раздор","Мрак","Тиран","Вихрь","Ярость","Тотем бессмертия"};
    static final int[] tones={0xbd52ff,0,0xff842e,0x52ed5e,0xff2121,0x336cff,0xffdc32,0x28ffab,0x49cfff,0xbeff2c,0x00eafa,0xb529ff,0xffffff,0xff0be1,0xff88a9};
    net.minecraft.world.item.ItemStack stack(String id){
        boolean chip=id.startsWith("chip_");
        var result=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft",chip?"totem_of_undying":id)).orElseThrow().value().getDefaultInstance();
        if(chip){
            int index=java.util.Arrays.asList(items[5].split(" ")).indexOf(id);
            if(index>=0&&index<8&&Catalog.indications[index]!=null)
                result.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Cergif.id(Catalog.indications[index]));
        }
        return result;
    }
    static final java.util.Properties titles=new java.util.Properties();
    String title(String id){
        if(titles.isEmpty()){
            try(var in=TextureScreen.class.getResourceAsStream("/assets/localtexturestudio/items_ru.properties")){
                titles.load(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8));
            }catch(java.io.IOException ignored){}
        }
        return titles.getProperty(id,minecraft.level==null?id:stack(id).getHoverName().getString());
    }
    static int tone(int n){return n<15?n:2+(n-15)%11;}
    int effect(){return Math.max(0,Catalog.names(2,0).indexOf(selected));}
    static boolean[][] blade;
    void glint(int x,int y,int side,int n,float angle){
        if(n==1||!flags[1]||n<0)return;
        if(blade==null){
            blade=new boolean[16][16];
            try(var stream=net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft","textures/item/netherite_sword.png")).orElseThrow().open()){
                var image=javax.imageio.ImageIO.read(stream);
                for(int i=0;i<16;i++)for(int j=0;j<16;j++)blade[i][j]=(image.getRGB(i*image.getWidth()/16,j*image.getHeight()/16)>>>24)>128;
            }catch(Exception ignored){}
        }
        var m=g.pose();m.pushMatrix();m.translate(x,y);Relief.project(m,new org.joml.Quaternionf().rotateX(side>125?pitch:0).rotateY(angle));
        m.scale(side/16f,side/16f);m.translate(-8,-8);
        boolean reverse=Math.cos(angle)<0;
        if(reverse){m.translate(16,0);m.scale(-1,1);}
        double band=(System.currentTimeMillis()%2300)/2300.*24-4;
        for(int i=0;i<16;i++)for(int j=0;j<16;j++)if(blade[i][j]){
            double d=i+j*.32-band;
            int alpha=(int)(220*Math.exp(-d*d/2.5))+(n==0?100:0);
            if(n>=15)alpha=switch((n-15)/11){
                case 0->(int)(115+110*Math.cos((i-j)*.7+band));
                case 1->(int)(100+98*Math.sin(band));
                case 2->(int)(235*Math.pow(Math.max(0,Math.sin(i*37+j*29+band)),14));
                default->(int)(150+75*Math.cos((i+j)*.3+band*.3));
            };
            int x0=reverse?15-i:i;
            if(alpha>2)g.fill(x0,j,x0+1,j+1,(Math.min(255,alpha)<<24)|tones[tone(n)]);
        }
        m.popMatrix();
    }
    void navigationItem(String id,int x,int y,int side){
        // Block replacements patch the atlas. Use the original resource for their icons.
        var base=Variant.plain(id);if(minecraft.level==null){Relief.of(base).card(g,x,y,side);return;}
        if(base.cube()&&!id.equals("chest")&&Relief.of(base).card(g,x,y,side))return;
        var m=g.pose();m.pushMatrix();
        try{
            m.translate(x-side/2,y-side/2);m.scale(side/16f,side/16f);
            LiveTextures.drawIcon(g,stack(id));
        }finally{m.popMatrix();}
    }
    void item(String id,int x,int y,int side){if(minecraft.level==null){Relief.of(Variant.plain(id)).card(g,x,y,side);return;}
        var m=g.pose();m.pushMatrix();m.translate(x-side/2,y-side/2);m.scale(side/16f,side/16f);
        g.item(stack(id),0,0);m.popMatrix();
    }
    void toggle(String s,int x,int y,int w,int k){
        hit(x,y-21,w,42,()->{flags[k]=!flags[k];if(k<2)LiveTextures.settings();LiveTextures.saveState();sound=flags[k]?"on":"off";});
        label(s,x,y,22,ink,false,false,w-55);
        box(x+w-48,y-12,48,25,13,mix(0xff36363b,accent,switches[k]));
        switches[k]+=((flags[k]?1:0)-switches[k])*ease;
        rounded(g,x+w-45+Math.round(23*switches[k]),y-9,19,19,10,flags[k]?-1:0xff999999);
    }
    void slider(String name,int x,int y,int w,int value,int max,java.util.function.IntConsumer setter){
        hit(x-10,y-13,w+20,26,()->{drag=()->setter.accept(Math.clamp((mx-x)*max/w,0,max));drag.run();},true);
        int t=Math.round(motion("slider/"+name,w*(float)value/max));
        rounded(g,x,y-4,w,8,4,mix(card,ink,.19));
        rounded(g,x,y-4,t,8,4,accent);
        outline(g,x+t-10,y-10,20,20,10,mix(card,ink,.35),0xfff5f5f6);
    }
    void flash(String s){notice=s;until=System.currentTimeMillis()+1600;}
    private Skin current(){return new Skin(cat,sub,mat,selected,pigments[0],pigments[1],pigments[2],alpha);}
    private String offsetKey(){return mode+":"+cat+":"+sub+":"+mat;}
    private void saveOffset(){savedOffsets.put(offsetKey(),offset);}
    private int savedOffset(){
        return savedOffsets.getOrDefault(offsetKey(),savedOffsets.getOrDefault(mode+":"+cat+":"+sub,0));
    }
    private void restoreGuiState(){
        mode=Math.clamp(savedMode,0,2);
        page=Math.clamp(savedPage,0,pages.length-1);
        cat=Math.clamp(savedCat,0,cats.length-1);
        System.arraycopy(savedSubs,0,subs,0,subs.length);
        System.arraycopy(savedMats,0,mats,0,mats.length);
        int maxSub=Catalog.items[cat].split(" ").length-1;
        sub=Math.clamp(subs[cat],0,cat==0&&Catalog.names(0,10).size()==1?9:maxSub);
        mat=Math.clamp(mats[cat],0,5);
        scroll=Math.clamp(savedScroll,0,maxCategoryScroll());
        behaviorScroll=Math.clamp(savedBehaviorScroll,0,134);
        edit=Math.clamp(savedEdit,0,3);
        sample=Math.clamp(savedSample,0,1);
        light=Math.clamp(savedLight,0,300);
        applyGroup=savedApplyGroup;
        for(int i=0;i<switches.length;i++)switches[i]=flags[i]?1f:0f;
        resetSelection(false);
        layer=Math.clamp(savedLayer,0,2);
        query=savedQuery==null?"":savedQuery;
        offset=savedOffset();
        smoothSide=scroll;
        smoothGrid=offset;
        previousView=mode*100000+page*10000+cat*100+sub*6+mat;
    }
    private void saveNavState(){
        saveOffset();
        subs[cat]=sub;
        mats[cat]=mat;
        System.arraycopy(subs,0,savedSubs,0,subs.length);
        System.arraycopy(mats,0,savedMats,0,mats.length);
        savedMode=mode;savedPage=page;savedCat=cat;
        savedScroll=scroll;savedBehaviorScroll=behaviorScroll;
        savedQuery=query;savedLayer=layer;savedEdit=edit;savedSample=sample;
        savedLight=light;savedApplyGroup=applyGroup;
    }
    void saveGuiState(){
        remember();
        saveNavState();
    }
    static void loadState(java.util.Properties p){
        String style=p.getProperty("style");
        if(style!=null)applyStyleCode(style);
        String fl=p.getProperty("flags");
        if(fl!=null){
            String[] parts=fl.split(",");
            for(int i=0;i<Math.min(flags.length,parts.length);i++)flags[i]=Boolean.parseBoolean(parts[i]);
        }
        highlight=parseInt(p.getProperty("highlight"),highlight,0,150);
        cardGlow=parseInt(p.getProperty("cardGlow"),cardGlow,0,100);
        savedLight=parseInt(p.getProperty("light"),savedLight,0,300);
        MenuSound.volume=parseInt(p.getProperty("soundVolume"),MenuSound.volume,0,200);
        MenuSound.theme=parseInt(p.getProperty("soundTheme"),MenuSound.theme,0,3);
        for(int i=0;i<slots.length;i++){
            String s=p.getProperty("slot."+i);
            slots[i]=s!=null&&!s.isEmpty()?s:null;
        }
        savedMode=parseInt(p.getProperty("gui.mode"),0,0,2);
        savedPage=parseInt(p.getProperty("gui.page"),0,0,pages.length-1);
        savedCat=parseInt(p.getProperty("gui.cat"),0,0,cats.length-1);
        savedScroll=Math.max(0,parseInt(p.getProperty("gui.scroll"),0,0,10000));
        savedBehaviorScroll=parseInt(p.getProperty("gui.behaviorScroll"),0,0,134);
        savedLayer=parseInt(p.getProperty("gui.layer"),0,0,2);
        savedEdit=parseInt(p.getProperty("gui.edit"),0,0,3);
        savedSample=parseInt(p.getProperty("gui.sample"),0,0,1);
        savedApplyGroup=Boolean.parseBoolean(p.getProperty("gui.applyGroup","false"));
        savedQuery=p.getProperty("gui.query","");
        for(int i=0;i<20;i++){
            savedSubs[i]=Math.max(0,parseInt(p.getProperty("gui.sub."+i),0,0,32));
            savedMats[i]=parseInt(p.getProperty("gui.mat."+i),0,0,5);
        }
        savedOffsets.clear();
        savedDrafts.clear();
        for(String key:p.stringPropertyNames()){
            if(key.startsWith("gui.offset.")){
                try{savedOffsets.put(key.substring("gui.offset.".length()),Math.max(0,Integer.parseInt(p.getProperty(key))));}
                catch(RuntimeException ignored){}
            }else if(key.startsWith("draft.")){
                try{
                    Skin skin=Skin.parse(p.getProperty(key));
                    savedDrafts.put(skin.key(),skin);
                }catch(RuntimeException ignored){}
            }
        }
    }
    static void saveState(java.util.Properties p){
        p.setProperty("style",code());
        var fb=new StringBuilder();
        for(int i=0;i<flags.length;i++){if(i>0)fb.append(',');fb.append(flags[i]);}
        p.setProperty("flags",fb.toString());
        p.setProperty("highlight",Integer.toString(highlight));
        p.setProperty("cardGlow",Integer.toString(cardGlow));
        p.setProperty("light",Integer.toString(savedLight));
        p.setProperty("soundVolume",Integer.toString(MenuSound.volume));
        p.setProperty("soundTheme",Integer.toString(MenuSound.theme));
        for(int i=0;i<slots.length;i++)if(slots[i]!=null)p.setProperty("slot."+i,slots[i]);
        p.setProperty("gui.mode",Integer.toString(savedMode));
        p.setProperty("gui.page",Integer.toString(savedPage));
        p.setProperty("gui.cat",Integer.toString(savedCat));
        p.setProperty("gui.scroll",Integer.toString(savedScroll));
        p.setProperty("gui.behaviorScroll",Integer.toString(savedBehaviorScroll));
        p.setProperty("gui.layer",Integer.toString(savedLayer));
        p.setProperty("gui.edit",Integer.toString(savedEdit));
        p.setProperty("gui.sample",Integer.toString(savedSample));
        p.setProperty("gui.applyGroup",Boolean.toString(savedApplyGroup));
        p.setProperty("gui.query",savedQuery==null?"":savedQuery);
        for(int i=0;i<20;i++){
            if(savedSubs[i]!=0)p.setProperty("gui.sub."+i,Integer.toString(savedSubs[i]));
            if(savedMats[i]!=0)p.setProperty("gui.mat."+i,Integer.toString(savedMats[i]));
        }
        savedOffsets.forEach((k,v)->{if(v!=null&&v>0)p.setProperty("gui.offset."+k,Integer.toString(v));});
        savedDrafts.forEach((k,v)->p.setProperty("draft."+k,v.save()));
    }
    private static int parseInt(String raw,int fallback,int min,int max){
        if(raw==null)return fallback;
        try{return Math.clamp(Integer.parseInt(raw.trim()),min,max);}
        catch(RuntimeException ignored){return fallback;}
    }
    private void remember(){
        Skin choice=current();
        if(!choice.original()||LiveTextures.saved(choice.key())!=null)drafts.put(choice.key(),choice);
        else drafts.remove(choice.key());
    }
    private net.minecraft.client.input.MouseButtonEvent testMouse(double x,double y,int button){
        return new net.minecraft.client.input.MouseButtonEvent(width*.5+(x-784)*scale,height*.5+(y-476)*scale,
            new net.minecraft.client.input.MouseButtonInfo(button,0));
    }
    void checkMouse(){
        int left=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
        var down=testMouse(285,205,left);
        var moved=testMouse(285,340,left);
        if(!mouseClicked(down,false)||draggingBar!=1||!mouseDragged(moved,0,135*scale)||scroll<=0
                ||!mouseReleased(moved)||drag!=null||draggingBar!=0)throw new AssertionError("Scrollbar drag");
        scroll=0;smoothSide=0;
        var row=hits.stream().filter(h->h.x==33&&h.w==250).skip(1).findFirst().orElseThrow();
        int y=row.y+row.h/2;
        if(mouseClicked(testMouse(125,y,com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT),false))
            throw new AssertionError("Right click selected category");
        var click=testMouse(125,y,left);
        if(!mouseClicked(click,false)||cat!=1||!mouseReleased(click))throw new AssertionError("Category click");
        System.out.println("MOUSE PASS: category, scroll drag, release, secondary button");
    }
    void checkCategory(int index){
        cat=index;sub=mat=mode=offset=0;reset();
        var list=Catalog.names(cat,sub);
        if(list.size()>1)selected=list.get(1);
        System.out.println("PORT CHECK "+cat+" "+list.size());
    }
    private void reset(){resetSelection(true);}
    private void resetSelection(boolean clearQuery){
        String key=Skin.key(cat,sub,mat);
        Skin skin=drafts.getOrDefault(key,LiveTextures.saved(key));
        selected=Catalog.names(cat,sub).get(Catalog.defaultIndex(cat));
        alpha=layer=0;
        if(clearQuery)query="";
        offset=savedOffset();
        smoothGrid=offset;
        changed=System.currentTimeMillis();
        pigments=new int[]{switch(cat){case 0->0xffd8d8e0;case 3->0xfff2cf4a;case 5->0xffe53935;case 2->0xffcb69fc;case 9->0xff000000|Variant.potions[sub];default->0xffa45bf0;},0xff856643,0xff39303b};
        if(skin!=null){selected=skin.name();pigments=skin.pigments();alpha=skin.alpha();}
    }
    void commit(boolean clear){
        boolean group=applyGroup&&(cat==5||cat==9);
        Skin choice=current();
        var changes=new ArrayList<Skin>();
        for(int i=0;i<(group?(cat==5?9:7):1);i++){
            if(group&&cat==5&&i==8&&Catalog.indication(choice.name()))continue;
            Skin skin=group?choice.forSub(i):choice;
            drafts.remove(skin.key());
            changes.add(skin);
        }
        saveNavState();
        if(!clear&&flags[0]){
            sound="apply";
            boolean applied=LiveTextures.apply(changes,false);
            minecraft.gui.setScreen(new ApplyScreen(previous,optionTitle(selected),()->applied));
            return;
        }
        boolean saved=LiveTextures.apply(changes,clear);
        if(clear)reset();
        sound=clear?"reset":"apply";
        flash(!saved?"Не удалось записать настройки":clear?"Сброшено":flags[0]?"Применено • "+optionTitle(selected):"Сохранено • замена отключена");
    }
    // The default 100% scale matches the former 70% size on every display.
    float menuScale(float percent){
        float base=Math.min(width/1760f,height/1000f);
        return base*.70f*percent/100f;
    }
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor c,int x,int y,float delta){
        long now=System.nanoTime();
        elapsed=Math.min(.1f,(now-lastFrame)/1e9f);
        ease=(float)(1-Math.exp(-(now-lastFrame)/63000000.));lastFrame=now;
        int view=mode*100000+page*10000+cat*100+sub*6+mat;
        if(previousView!=view){previousView=view;spin=0;goalYaw=goalPitch=yaw=pitch=0;transition=changed=System.currentTimeMillis();smoothGrid=offset;}
        g=c;hits.clear();scrollBars.clear();
        Relief.trim(256);Typeface.clean(false);
        var win=minecraft.getWindow();
        Typeface.screenScale=win.getWidth()/(float)width;
        Typeface.screenScaleY=win.getHeight()/(float)height;
        displayedZoom=motion("zoom",zoom);
        displayedRadius=motion("radius",round);
        displayedShadow=motion("shadow",shadow);
        scale=menuScale(displayedZoom);
        mx=(int)((x-width*.5)/scale+784);my=(int)((y-height*.5)/scale+476);
        if(drag!=null)drag.run();
        int targetAccent=accent,targetBg=bg,targetCard=card,targetInk=ink;
        accent=paintedAccent=blendTo(paintedAccent,targetAccent);
        bg=paintedBg=blendTo(paintedBg,targetBg);
        card=paintedCard=blendTo(paintedCard,targetCard);
        ink=paintedInk=blendTo(paintedInk,targetInk);
        var m=g.pose();m.pushMatrix();m.translate(width*.5f,height*.5f);m.scale(scale,scale);m.translate(-784,-476);
        g.fill(-5000,-5000,5000,5000,0x99000000);
        for(int i=24;i>0;i-=3)box(-i,4-i,1568+i*2,868+i*2,32+i,Math.round(22*displayedShadow/100)<<24);
        if(border>0){int b=1+border/20;box(-b,-b,1568+2*b,868+2*b,32,mix(bg,ink,contrast/400.));} box(0,0,1568,868,32,bg&0xffffff|255*opacity/100<<24);
        box(22,22,274,700,22,mix(bg,card,.65));
        Brand.draw(g,accent);
        label("t.me/fuzzcl",159,143,26,mix(ink,theme==9?0xff000000:-1,.36),true,true,215);
        if(mode==2)settings();else {catalog();quickMenu();}
        for(int i=9;i>0;i-=3)box(640-i,874-i,288+2*i,90+2*i,30+i,0x10000000);
        box(640,872,288,92,30,bg);
        int dockSelectionX=Math.round(motion("dockSelectionX",650+mode*92));
        rounded(g,dockSelectionX,884,84,68,18,0x38000000|(accent&0xffffff));
        for(int i=0;i<3;i++){
            int k=i,l=646+i*92;
            boolean over=hit(l,878,92,80,()->{saveOffset();mode=k;offset=savedOffset();smoothGrid=offset;searching=hex=binding=quick=false;});
            float selected=fade("dock"+i,mode==i),focus=fade("dockOver"+i,over);
            if(focus>.01f&&i!=mode)rounded(g,l+4,884,84,68,18,(Math.round(17*focus)<<24)|(ink&0xffffff));
            int lift=Math.round(2*focus);
            int color=mix(mix(ink,accent,.78*selected),accent,.35*focus);
            symbol(g,switch(i){case 0->"dock_studio";case 1->"dock_presets";default->"dock_look";},
                l+46,918-lift,i==1?39:36,color);
        }
        boolean telegram=hit(1405,892,163,42,()->net.minecraft.util.Util.getPlatform().openUri(java.net.URI.create("https://t.me/fuzzcl")));
        float telegramFocus=fade("telegram",telegram);
        box(1405,892,163,42,16,mix(card,ink,.08*telegramFocus));
        symbol(g,"link",1428,913,20,mix(ink,accent,.65*telegramFocus));
        label("Telegram",1450,913,22,mix(ink,theme==9?0xff000000:-1,.35),false,false,103);
        if(flags[4])for(int i=0;i<10;i++){
            double t=System.currentTimeMillis()/1300.+i*37;
            int a=(int)(155*(1+Math.sin(t))/2);
            int u=(int)(780+730*Math.sin(i*12.7)+14*Math.cos(t)),v=(int)(428+383*Math.cos(i*26.3)+28*Math.sin(t));
            glow(u,v,45,45,0xffaf63,a/2);
            rounded(g,u-2,v-2,4,4,2,(a<<24)|0xffcd93);
        }
        if(System.currentTimeMillis()<until){box(518,790,532,56,16,0xff26262a);mid(notice,518,818,532,0xffffffff);}
        m.popMatrix();
        accent=targetAccent;bg=targetBg;card=targetCard;ink=targetInk;
    }
    @Override public void removed(){
        saveGuiState();
        LiveTextures.saveState();
        MenuSound.ui("close");Typeface.clean(true); UiRaster.clear(); Relief.clear(); super.removed();
    }
    void nav(String s,int y,int i,boolean active,Runnable fn){
        int visibleY=Math.max(166,y);
        int visibleHeight=Math.min(y+51,720)-visibleY;
        boolean over=visibleHeight>0&&hit(33,visibleY,250,visibleHeight,fn);
        float hover=fade("navOver"+mode+"/"+i,over);
        float highlight=fade("nav"+mode+"/"+i,active);
        if(hover>.01&&!active)box(33,y,247,51,16,(Math.round(20*hover)<<24)|(ink&0xffffff));
        int dx=Math.round(3*hover);
        if(mode==2)symbol(g,"star,color,corner,opacity,text,motion,keys".split(",")[i],65+dx,y+25,26,mix(ink,accent,highlight));
        else if(i==8)picture(g,id("textures/gui/hit.png"),49+dx,y+5,40,40,32,32);
        else navigationItem(i==5?"totem_of_undying":items[i].split(" ")[i==3||i==4?1:i==6?3:0],69+dx,y+25,42+Math.round(hover*3));
        label(s,101+dx,y+25,22,mix(ink,accent,highlight),false,active,159);
    }
    void navSelection(int rowY,int scrollOffset){
        int y=Math.round(motion("navPosition"+mode,rowY))-scrollOffset;
        int fill=mix(card,accent,.145);
        outline(g,33,y,247,51,16,mix(fill,accent,.23),fill);
        rounded(g,38,y+12,4,27,2,accent);
    }
    int categoryY(int category){
        return 184+category*56+37*(1+(category>=6?1:0)+(category>=16?1:0));
    }
    int maxCategoryScroll(){
        return Math.max(0,categoryY(cats.length-1)+51+18-720);
    }
    // Place the icon and the measured text as one centered group.
    void headerButton(String icon,String title,int x,int width,boolean muted,Runnable action){
        boolean over=hit(x,22,width,46,action);
        float focus=fade("header"+icon,over||icon.equals("search")&&searching);
        box(x,22,width,46,16,mix(card,ink,.07*focus));
        int color=muted?mix(ink,DIM,.6):ink;
        int glyph=18,gap=10;
        int available=width-24-glyph-gap;
        float em=22*size/100f;
        int textWidth=Math.min(available,Math.round(Typeface.get(TextureScreen.font,flags[6]).width(title)*em/40));
        int start=x+(width-glyph-gap-textWidth)/2;
        symbol(g,icon,start+glyph/2,45,glyph,color);
        label(title,start+glyph+gap,45,22,color,false,false,available);
    }
    String potionTitle(int i){
        return i==0?"Зелье Ассасина":new String[]{"","Красное зелье","Бирюзовое зелье","Зелёное зелье","Белое зелье","Синее зелье","Розовое зелье"}[i];
    }
    void catalog(){
        String tip=null;int tipX=0,tipY=0;
        if(draggingBar!=1)smoothSide+=(scroll-smoothSide)*ease;
        g.enableScissor(24,166,298,720);
        navSelection(categoryY(cat),Math.round(smoothSide));
        int y=184-Math.round(smoothSide);
        for(int i=0;i<cats.length;i++){
            int k=i;
            if(i==0||i==6||i==16){
                if(y>=130&&y<720)label(i==0?"ПРЕДМЕТЫ":i==6?"РЕСУРСЫ":"ИНТЕРФЕЙС",47,y+17,18,mix(ink,DIM,.6),false,false,210);
                y+=37;
            }
            if(y>=114&&y<=720)nav(cats[i],y,i,i==cat,()->{remember();saveOffset();subs[cat]=sub;mats[cat]=mat;cat=k;sub=Math.clamp(subs[k],0,k==0&&Catalog.names(0,10).size()==1?9:items[k].split(" ").length-1);mat=mats[k];reset();});
            y+=56;
        }
        g.disableScissor();
        scrollBar(1,285,174,532,230,maxCategoryScroll(),smoothSide,v->{smoothSide=v;scroll=Math.round(v);});
        box(22,739,274,106,22,card);toggle("Замена",45,768,229,0);toggle("Блеск",45,816,229,1);
        String[] row=items[cat].split(" ");
        if(cat==0&&Catalog.names(0,10).size()==1)row=java.util.Arrays.copyOf(row,10);
        if(cat==2)row[0]="netherite_sword";
        String id=row[sub];
        boolean materials=cat==0&&sub<5||cat==1&&sub==0;
        if(materials)id=(cat==0?"netherite diamond iron golden stone wooden":"netherite diamond iron golden chainmail leather").split(" ")[mat]+id.substring(id.indexOf('_'));
        String name=cat==5?talismans[sub]:cat==2?"Глинт":cat==4?misc[sub]:cat==8?soundTabs[sub]:cat==9?potionTitle(sub):cat==14?"Контур":cat==19?"Текст игры":cat==16?"Быстрый доступ":cat==17?"Здоровье босса":cat==7?"Поверхность":title(id);
        int len=Math.min(240,(int)(Typeface.get(TextureScreen.font,true).width(cats[cat])*28*size/4000f)+20);
        label(cats[cat],324,44,28,mix(ink,theme==9?0xff000000:-1,.36),false,true,len-12);
        if(cat!=2)label(name,324+len,44,23,DIM,false,false,375-len);
        headerButton("save","Сохранить всё",710,214,false,()->{
            remember();saveNavState();
            sound="apply";
            if(LiveTextures.apply(drafts.values(),false)){drafts.clear();flash("Сохранено");}
            else flash("Не удалось записать настройки");
        });
        headerButton("search",query.isEmpty()?(searching?"|":"Поиск…"):query,940,180,
            query.isEmpty()&&!searching,()->searching=true);

        int n=Math.min(8,row.length);if(row.length<=11)n=row.length;
        int w=834/n;
        int stripH=Math.round(motion("stripH",row.length>11?134:67));
        box(324,89,840,stripH,19,card);
        int slot=sub;
        if(cat==5){
            for(int i=0;i<talismanOrder.length;i++)if(talismanOrder[i]==sub)slot=i;
        }
        int highlightX=Math.round(motion("stripX",330+slot%n*w));
        int highlightY=Math.round(motion("stripY",95+slot/n*67));
        int highlightW=Math.round(motion("stripW",w-6));
        g.enableScissor(324,89,1164,89+stripH);
        if(row.length>1){
            int fill=mix(card,accent,.15);
            outline(g,highlightX,highlightY,Math.min(1158-highlightX,highlightW),56,15,mix(fill,accent,.30),fill);
        }
        for(int i=0;i<row.length;i++){
            int k=cat==5?talismanOrder[i]:i,x=330+i%n*w,t=95+i/n*67;
            int visibleHeight=Math.min(56,89+stripH-t);
            boolean hovering=visibleHeight>0&&hit(x,t,w-6,visibleHeight,()->{if(sub!=k){remember();saveOffset();sub=k;mat=0;reset();}})&&!(quick&&my<124&&mx>890);
            float focus=fade("item"+cat+"/"+i,hovering);
            float chosen=fade("stripSelected"+cat+"/"+i,k==sub);
            if(focus>.01&&k!=sub)box(x,t,w-6,56,15,(Math.round(22*focus)<<24)|(ink&0xffffff));
            float appear=flags[5]?(float)Math.exp(-Math.max(0,System.currentTimeMillis()-transition-i*4)/64.):0;
            int iconSize=44;
            int iconY=t+28+Math.round(appear*8-focus*3-chosen*2);
            if(cat==9)Relief.of(Variant.choose(row[i],9,i,0,0,pigments)).card(g,x+w/2-3,iconY,iconSize);
            else if(cat==5){
                var icon=k==8?LiveTextures.mc("textures/item/totem_of_undying.png"):StudioGui.id("textures/gui/talismans/"+row[k]+".png");
                picture(g,icon,x+w/2-3-23,iconY-23,46,46,16,16);
            }else if(cat==8){
                int textWidth=Math.round(Typeface.get(TextureScreen.font,true).width(soundTabs[i])*22*size/4000f);
                int start=x+(w-6-textWidth-53)/2;
                navigationItem(row[i],start+19,iconY,38);
                label(soundTabs[i],start+53,t+28,22,k==sub?accent:ink,false,true,w-70);
            }else navigationItem(row[i],x+w/2-3,iconY,iconSize);
            if(cat==2)glint(x+w/2-3,iconY,iconSize,0,0);
            if(hovering&&cat!=8){
                tipX=x+(w-6)/2;tipY=t-5;
                tip=cat==0?tools[i]:cat==1?(i==0?"Броня":"Элитры"):cat==5?talismans[k]:cat==2?"Глинт":cat==4?misc[i]:cat==9?potionTitle(i):row.length==1?name:title(row[i]);
            }
        }
        g.disableScissor();
        y=101+stripH;
        int matHeight=Math.round(motion("matHeight",materials?62:0));
        if(matHeight>0)g.enableScissor(324,y,1164,y+matHeight);
        if(matHeight>0){
            box(324,y,840,50,18,card);
            for(int i=0;i<6;i++){
                int k=i;
                if(materials)btn((cat==0?"Незерит Алмаз Железо Золото Камень Дерево":"Незерит Алмаз Железо Золото Кольчуга Кожа").split(" ")[i],330+140*i,y+5,126,40,i==mat,()->{if(mat!=k){remember();saveOffset();mat=k;reset();}});
            }
        }
        if(matHeight>0)g.disableScissor();
        y+=matHeight;
        var catalog=Catalog.names(cat,sub);
        var names=new ArrayList<String>();
        Skin saved=LiveTextures.saved(Skin.key(cat,sub,mat));
        String needle=query.toLowerCase(java.util.Locale.ROOT);
        for(String s:catalog){
            if(mode==1&&(saved==null||!saved.name().equals(s)))continue;
            if(needle.isEmpty()||s.toLowerCase(java.util.Locale.ROOT).contains(needle)||optionTitle(s).toLowerCase(java.util.Locale.ROOT).contains(needle))names.add(s);
        }
        txt(mode==1?"Сохранённые":cat==5?"Стиль":"Варианты",324,y+19);
        label(""+names.size(),mode==1?500:455,y+19,21,DIM,false,false,70);
        if(cat==1&&sub==0)toggle("Убрать отделку",892,y+19,272,2);
        y+=45;
        int columns=cat==16?2:cat==17?3:5;
        int visibleRows=cat==16||cat==17?4:3;
        int gap=14,step=Math.round((840+gap)/(float)columns),cardWidth=step-gap;
        int h=(834-y+13)/visibleRows-13;
        int totalRows=(names.size()+columns-1)/columns;
        offset=Math.clamp(offset,0,Math.max(0,totalRows-visibleRows));
        if(names.isEmpty())mid(mode==1?"Нет сохранённых вариантов":"Ничего не найдено",324,y+105,840,DIM);
        if(draggingBar!=2)smoothGrid+=(offset-smoothGrid)*ease;
        g.enableScissor(323,y,1171,846);
        for(int i=0;i<names.size();i++){
            String s=names.get(i);
            int x=324+i%columns*step,t=y+Math.round((i/columns-smoothGrid)*(h+13));
            if(t+h<y||t>846)continue;
            int variant=catalog.indexOf(s);
            double reveal=flags[5]?Math.clamp((System.currentTimeMillis()-transition-(i%columns+Math.max(0,i/columns-offset))*12)/190.,0.,1.):1;
            t+=Math.round((float)(16*Math.pow(1-reveal,3)));
            boolean on=s.equals(selected);
            boolean over=hit(x,Math.max(y,t),cardWidth,Math.min(t+h,846)-Math.max(y,t),()->{selected=s;remember();spin=0;goalYaw=goalPitch=0;changed=System.currentTimeMillis();
                if(cat==8){
                    String code=Catalog.sprite(cat,sub,variant,0);
                    MenuSound.sample(sub,code);
                    sound=null;
                }else sound="select";
            });
            String key="choice"+previousView+"/"+variant;
            float active=fade(key+"selected",on)*highlight/100f,focus=fade(key+"hover",over);
            int fill=mix(mix(card,ink,.055*focus),accent,.09*active);
            if(active>.02||focus>.02)outline(g,x,t,cardWidth,h,Math.round(displayedRadius),mix(fill,accent,.37*active+.14*focus),fill);
            else box(x,t,cardWidth,h,18,card);
            if(cardGlow>0)glow(x+cardWidth/2,t+h/2-14,150,140,accent,cardGlow*2);
            if(cat==16||cat==17){
                hudPreview(Variant.choose(id,cat,sub,variant,0,pigments),x+cardWidth/2,t+(h-32)/2,cardWidth-32,false);
            }else if(cat==1&&sub==0){
                for(int j=0;j<4;j++)cardModel(id.replace("chestplate",armorParts[j]),variant,j,x+49+j%2*60,t+45+j/2*60,46);
            }else {
                int side=84,iconY=t+h/2-14-Math.round(focus*4+active*2);
                cardModel(id,variant,1,x+78,iconY,side);
            }
            label(optionTitle(s),x+cardWidth/2,t+h-19,22,mix(ink,accent,Math.min(1,active)),true,on,cardWidth-12);
        }
        g.disableScissor();
        if(totalRows>visibleRows)scrollBar(2,1180,y,845-y,(845-y)*visibleRows/totalRows,totalRows-visibleRows,smoothGrid,v->{smoothGrid=v;offset=Math.round(v);});
        boolean group=cat==5||cat==9,trans=cat==0||cat==3||cat==4||cat==5||cat==10||cat==11||cat==12||cat==13||cat>=15&&cat<=18;
        int top=Math.round(motion("previewHeight",445+(trans?0:38)-(group?56:0)));
        box(1192,22,354,top-38,23,card);
        preview(Variant.choose(id,cat,sub,catalog.indexOf(selected),1,pigments),top/2-35,Math.min(244,top-201));
        if(tip!=null&&flags[TOOLTIPS]){
            int width=(int)(Typeface.get(TextureScreen.font,false).width(tip)*.55)+32;
            var tooltip=g.pose();tooltip.pushMatrix();tooltip.translate(0,0);
            box(tipX-width/2,tipY-39,width,39,12,mix(card,ink,.1));
            mid(tip,tipX-width/2,tipY-20,width,ink);tooltip.popMatrix();
        }
        label(optionTitle(selected),1369,top-88,26,mix(ink,theme==9?0xff000000:-1,.36),true,true,320);
        mid(name,1192,top-56,354,DIM);
        box(1192,top,354,779-top,22,card);
        if(cat==8)soundPanel(top);
        else if(cat==14)outlinePanel(top);
        else {
            int inner=mix(card,ink,.075);
            box(1215,top+19,308,49,13,inner);
            int tabX=Math.round(motion("layerX",1218+layer*103));
            box(tabX,top+22,96,43,10,mix(inner,accent,.14));
            for(int i=0;i<3;i++){
                int k=i,x=1215+i*103;
                String title=(cat==0?"Лезвие Рукоять Тени":cat==9?"Жидкость Стекло Пробка":"Основа Детали Тени").split(" ")[i];
                boolean over=hit(x,top+19,101,49,()->layer=k);
                float lit=fade("layer"+i,i==layer||over);
                label(title,x+50,top+34,19,mix(ink,accent,lit),true,i==layer,92);
                rounded(g,x+22,top+54,56,4,2,pigments[i]);
            }
            picker(1215,top+80,308,117);
            if(trans){label("Прозрачность "+alpha+"%",1215,top+300,18,ink,false,false,164);slider("itemOpacity",1405,top+300,109,alpha,100,v->alpha=v);}
            if(group)for(int i=0;i<2;i++){int k=i;btn(i==0?"К одному":"Ко всем",1215+158*i,713,150,46,applyGroup==(k==1),()->applyGroup=k==1);}
        }
        boolean resetOver=hit(1192,795,145,50,()->commit(true));
        box(1192,795,145,50,17,mix(card,ink,.08*fade("resetItem",resetOver)));
        label("Сбросить",1264,820,23,ink,true,false,125);
        boolean apply=hit(1352,795,194,50,()->commit(false));
        box(1352,795,194,50,17,mix(mix(bg,accent,.9),-1,.16*fade("apply",apply)));
        label("Взять в игру",1449,820,23,0xff121315,true,false,169);
    }
    private String optionTitle(String label){
        return Catalog.title(cat,sub,label);
    }
    private void soundPanel(int top){
        var pack=Cergif.find(current());
        int y=top+(779-top)/2;
        symbol(g,"sound",1369,y-76,46,accent);
        mid("Предпрослушивание",1192,y-26,354,ink);
        btn("Прослушать",1220,y+9,298,54,true,()->{
            MenuSound.sample(sub,pack==null?"":pack.code());
            sound=null;
        });
        var saved=LiveTextures.saved(current().key());
        label("В игре  ·  "+(saved==null?"Обычный":optionTitle(saved.name())),1369,y+96,19,DIM,true,false,308);
    }
    private void outlinePanel(int top){
        var pack=Cergif.find(current());
        int y=top+(779-top)/2;
        int color=pack==null?0xffffffff:pack.glow((System.currentTimeMillis()%3600)/3600.);
        box(1238,y-104,262,94,15,0xff252731);
        outline(g,1261,y-82,216,50,13,color,0xff252731);
        label("Контур",1369,y-57,21,color,true,true,180);
        mid("Цвет свечения",1192,y+26,354,ink);
        label(pack==null?"Как в игре":pack.key().equals("rainbow")?"Радужное":String.format("#%06X",color&0xffffff),
            1369,y+67,21,DIM,true,false,300);
    }
    void glow(int x,int y,int w,int h,int rgb,int strength){
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,StudioGui.id("textures/gui/glow.png"),x-w/2,y-h/2,0,0,w,h,256,256,256,256,(strength<<24)|(rgb&0xffffff));
    }
    private net.minecraft.world.item.ItemStack importedStack(Variant model){
        var result=stack(model.item());
        if(cat==9)result.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,new net.minecraft.world.item.alchemy.PotionContents(java.util.Optional.empty(),
            java.util.Optional.of(Variant.potions[sub]),java.util.List.of(),java.util.Optional.empty()));
        result.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Cergif.id(model.grid()));
        return result;
    }
    void cardModel(String id,int index,int part,int x,int y,int side){
        var model=Variant.choose(id,cat,sub,index,part,pigments);
        if(minecraft.level!=null&&model.nativeModel()){
            var m=g.pose();m.pushMatrix();
            m.translate(x-side/2,y-side/2);
            m.scale(side/16f,side/16f);
            g.item(importedStack(model),0,0);
            m.popMatrix();
            return;
        }
        if(!Relief.of(model).card(g,x,y,side))item(id,x,y,side);
    }
    private static final String[] hotbarItems={"diamond_sword","bow","golden_apple","ender_pearl","diamond_pickaxe",
        "totem_of_undying","water_bucket","obsidian","firework_rocket"};
    private net.minecraft.resources.Identifier barSprite(Cergif pack,String name){
        if(pack!=null){
            String key=pack.code().startsWith("bossbar/prism_")?name.substring(name.indexOf('_')+1):name;
            if(pack.extra().contains(key))
                return Cergif.id("textures/gui/"+pack.code()+"/"+key+".png");
        }
        return LiveTextures.mc("textures/gui/sprites/"+(cat==16?"hud/":"boss_bar/")+name+".png");
    }
    private void hotbar(Cergif pack,int x,int y,int width,boolean zoom,int selected){
        var m=g.pose();m.pushMatrix();
        int start=zoom?selected-1:0,slots=zoom?3:9;
        float scale=width/(slots*20+2f);
        m.translate(x-width/2f,y-11*scale);m.scale(scale,scale);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,barSprite(pack,"hotbar"),0,0,start*20,0,
            slots*20+2,22,slots*20+2,22,182,22,-1);
        picture(g,barSprite(pack,"hotbar_selection"),(selected-start)*20-1,-1,24,23,24,23);
        for(int i=0;i<slots;i++)item(hotbarItems[start+i],11+20*i,11,16);
        m.popMatrix();
    }
    private void hudPreview(Variant model,int x,int y,int width,boolean large){
        Cergif pack=model.imported();
        if(cat==16){
            int selected=large&&flags[5]?3+(int)(System.currentTimeMillis()/1800%3):4;
            int h=large?206:84;
            box(x-width/2-5,y-h/2,width+10,h,14,0xff303742);
            if(large)hotbar(pack,x,y-33,254,true,selected);
            hotbar(pack,x,large?y+63:y,width-12,false,selected);
        }else{
            int h=large?118:82;
            box(x-width/2-5,y-h/2,width+10,h,14,0xff292633);
            label("Дракон Края",x,y-14,large?23:18,0xfffaf7ff,true,true,width-12);
            int w=width-18,bh=large?12:9;
            int progress=large&&flags[5]?(int)Math.round(182*(.65+.25*Math.sin(System.currentTimeMillis()/1450.))):126;
            var m=g.pose();m.pushMatrix();
            m.translate(x-w/2f,y+8);m.scale(w/182f,bh/5f);
            picture(g,barSprite(pack,"purple_background"),0,0,182,5,182,5);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,barSprite(pack,"purple_progress"),0,0,0,0,progress,5,progress,5,182,5,-1);
            m.popMatrix();
        }
    }
    void preview(Variant model,int y,int side){
        String id=model.item();
        previewBottom=mode==2?315:y+side/2+27;
        if(mode!=2&&(cat==16||cat==17)){
            hudPreview(model,1369,y,310,true);
            return;
        }
        hit(1192,22,354,previewBottom-22,()->{
            long now=System.currentTimeMillis();
            if(now-lastDouble<300){spin=goalYaw=goalPitch=0;lastDouble=0;return;}
            lastDouble=now;inspecting=true;
        });
        int col=mode==2?accent:cat==2?tones[tone(effect())]:pigments[layer];
        if(flags[LIVE_LIGHT]){
            if(cat==0&&mode!=2&&col==0xffd8d8e0)col=0xffefb354;
            if(model.tint()!=0)col=model.tint();
            glow(1369,y,330,310,col,170*(100-alpha)/100);
            for(int i=0;i<5;i++){
                double t=System.currentTimeMillis()/870.+i*2.7;
                int x=1369+(int)(110*Math.sin(i*3.9)+6*Math.cos(t));
                int py=y+(int)(80*Math.cos(i*5.1)+12*Math.sin(t));
                int a=(int)(125+120*Math.cos(t));
                glow(x,py,33,33,col,a);rounded(g,x-2,py-2,4,4,2,a<<24|0xfff1dc);
            }
        }
        glow(1369,y+side/2+17,238,30,0xffffdab1,180);
        float age=Math.max(0,System.currentTimeMillis()-changed);
        float intro=flags[5]?(float)Math.exp(-age/76):0;
        float follow=flags[5]?Math.min(1,ease*(inspecting?2.3f:1.35f)):1;
        yaw+=(goalYaw-yaw)*follow; pitch+=(goalPitch-pitch)*follow;
        if(flags[AUTO_ROTATE]&&!inspecting)spin=(spin+elapsed*.67f)%6.283185f;
        float angle=yaw+spin+1.32f*intro;
        var rotation=new org.joml.Quaternionf().rotateX(pitch).rotateY(angle);
        int modelSide=Math.round(side*(1-.18f*intro));
        if(minecraft.level==null){Relief.of(model).draw(g,1369,y,modelSide,rotation);return;}if(model.nativeModel()||!Relief.of(model).draw(g,1369,y,modelSide,rotation)){
            var m=g.pose();m.pushMatrix();
            m.translate(1369,y);Relief.project(m,rotation);
            float unit=modelSide/16f;
            m.scale(unit,unit);m.translate(-8,-8);
            g.item(model.nativeModel()?importedStack(model):stack(id),0,0);m.popMatrix();
        }
    }
    int color(){return mode!=2?pigments[layer]:new int[]{accent,bg,card,ink}[edit];}
    void color(int c){if(mode!=2)pigments[layer]=c;else switch(edit){case 0->accent=c;case 1->bg=c;case 2->card=c;case 3->ink=c;}}
    float hue;
    void picker(int x,int y,int w,int h){
        int c=color();
        float[] hsv=Color.RGBtoHSB(c>>16&255,c>>8&255,c&255,null);
        if(hsv[1]>0)hue=hsv[0];
        hit(x,y,w,h,()->{drag=()->color(Color.HSBtoRGB(hue,Math.clamp((mx-x)/(float)w,0f,1f),Math.clamp(1-(my-y)/(float)h,0f,1f)));drag.run();});
        hit(x,y+h+12,w,24,()->{drag=()->{hue=Math.clamp((mx-x)/(float)w,0f,1f);color(Color.HSBtoRGB(hue,hsv[1],hsv[2]));};drag.run();});
        int radius=Math.round(13*displayedRadius/18);
        UiRaster.gradient(g,x,y,w,h,radius,hue,false);
        UiRaster.gradient(g,x,y+h+19,w,10,5,0,true);
        int cx=x+Math.round(motion("sat"+mode,w*hsv[1])),cy=y+Math.round(motion("val"+mode,h*(1-hsv[2])));
        int hx=x+Math.round(motion("hue"+mode,w*hue));
        ring(cx,cy,c);ring(hx,y+h+24,Color.HSBtoRGB(hue,1,1));
        int b=mode==2?410:w;
        boolean over=hit(x,y+h+47,b,38,()->{hex=true;buffer="";});
        box(x,y+h+47,b,38,13,mix(card,ink,.07+.05*fade("hex",over||hex)));
        label(hex?buffer+"|":String.format(mode==2?"#%06X":"%06X",c&0xffffff),x+39,y+h+66,22,ink,false,mode==2,190);
        rounded(g,x+12,y+h+57,18,18,9,c);
        if(mode!=2)label("HEX",x+w-48,y+h+66,16,DIM,false,false,42);
    }
    void ring(int x,int y,int c){
        rounded(g,x-10,y-8,20,20,10,0x88000000);
        rounded(g,x-9,y-9,18,18,9,0xfffafafa);
        rounded(g,x-6,y-6,12,12,6,c);
    }
    static int font=1,border,contrast=100,shadow=100;
    static String code(){return theme+","+accent+","+bg+","+card+","+ink+","+round+","+opacity+","+size+","+zoom+","+font+","+border+","+contrast+","+shadow;}
    record Snapshot(String style,int volume,int soundTheme,int highlight,int glow,boolean[] options){}
    static Snapshot snapshot(){
        return new Snapshot(code(),MenuSound.volume,MenuSound.theme,highlight,cardGlow,flags.clone());
    }
    static final Snapshot DEFAULT=snapshot();
    final Snapshot original=snapshot();
    void restore(Snapshot state){
        restore(state.style);
        MenuSound.volume=state.volume;
        MenuSound.theme=state.soundTheme;
        highlight=state.highlight;
        cardGlow=state.glow;
        flags=state.options.clone();
    }
    ArrayList<Snapshot> undo=new ArrayList<>(),redo=new ArrayList<>();
    static boolean applyStyleCode(String s){
        try{
            int[] p=java.util.Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray();
            if(p.length!=13)return false;
            theme=Math.clamp(p[0],0,11);accent=p[1]|0xff000000;bg=p[2]|0xff000000;card=p[3]|0xff000000;ink=p[4]|0xff000000;
            round=Math.clamp(p[5],0,36);opacity=Math.clamp(p[6],20,100);size=Math.clamp(p[7],85,120);zoom=Math.clamp(p[8],70,140);
            font=Math.clamp(p[9],0,8);border=Math.clamp(p[10],0,100);contrast=Math.clamp(p[11],0,400);shadow=Math.clamp(p[12],0,200);
            return true;
        }catch(Exception e){return false;}
    }
    void restore(String s){
        if(!applyStyleCode(s))flash("Неверный код стиля");
    }
    void preset(int i){
        theme=i;accent=0xff000000|accents[i];bg=0xff000000|backgrounds[i];ink=i==9?0xff282932:0xffd0d0d4;
        card=mix(bg,ink,.035);round=i==8?0:18;opacity=i==3?68:100;
    }
    void control(String s,int y,int v,int max,java.util.function.IntConsumer fn){
        txt(s,352,y);mid(v+"%",1054,y,92,DIM);slider(s,352,y+32,778,v,max,fn);
    }
    void option(String icon,String name,int y,int k){
        symbol(g,icon,369,y,23,flags[k]?accent:ink);
        toggle(name,394,y,741,k);
    }
    void behavior(){
        int dy=Math.round(motion("behaviorScroll",behaviorScroll));
        clippingOptions=true;
        g.enableScissor(323,82,1166,844);
        label("Звуки",330,102-dy,21,DIM,false,false,200);
        box(324,124-dy,840,215,22,card);
        option("sound","Звуки меню",164-dy,MENU_SOUNDS);
        box(346,196-dy,796,51,14,mix(card,ink,.07));
        int left=Math.round(motion("soundTheme",351+198*MenuSound.theme));
        box(left,201-dy,190,41,12,mix(card,accent,.16));
        for(int i=0;i<4;i++){
            int k=i,x=348+i*198;
            boolean over=hit(x,196-dy,198,51,()->{MenuSound.theme=k;sound="select";});
            label(MenuSound.labels[i],x+99,221-dy,21,i==MenuSound.theme?accent:over?TEXT:ink,true,false,184);
        }
        control("Громкость",274-dy,MenuSound.volume,200,v->MenuSound.volume=v);
        label("Меню и студия",330,376-dy,21,DIM,false,false,300);
        box(324,399-dy,840,406,22,card);
        option("glow","Живой свет за предметом",439-dy,LIVE_LIGHT);
        option("motion","Предмет сам крутится",495-dy,AUTO_ROTATE);
        option("help","Подсказки у кнопок",551-dy,TOOLTIPS);
        option("sparkle","Искры на фоне",607-dy,4);
        control("Подсветка выбранного",662-dy,highlight,150,v->highlight=v);
        control("Свечение в карточках",737-dy,cardGlow,100,v->cardGlow=v);
        label("Курсор",330,843-dy,21,DIM,false,false,300);
        box(324,866-dy,840,88,22,card);
        option("motion","Плавные анимации",910-dy,5);
        g.disableScissor();
        clippingOptions=false;
        scrollBar(3,1180,82,762,656,134,dy,v->{behaviorScroll=Math.round(v);motions.put("behaviorScroll",v);});
    }
    void settings(){
        navSelection(184+page*67,0);
        for(int i=0;i<7;i++){int k=i;nav(pages[i],184+i*67,i,page==i,()->page=k);}
        btn("←  Как было",22,730,274,51,false,()->{restore(original);sound="back";});
        btn("Сбросить",22,794,274,51,false,()->{restore(DEFAULT);sound="reset";});
        int len=(int)(Typeface.get(TextureScreen.font,true).width(pages[page])*28*size/4000f)+24;
        label(pages[page],324,45,28,ink,false,true,len-13);
        label(new String[]{"Готовый вид одним нажатием","Цвет выделения, фона, карточек и текста","Углы, рамки, тень и размер окна","Плотность фона окна","Шрифт, толщина и размер букв","Звуки и анимации","Кнопка, на которую открывается мод"}[page],324+len,45,20,DIM,false,false,717-len);
        for(int i=0;i<2;i++){
            int x=1075+45*i;
            var from=i==0?undo:redo;var to=i==0?redo:undo;
            symbol(g,i==0?"undo":"redo",x+19,45,27,from.isEmpty()?mix(bg,ink,.3):ink);
            hit(x,22,44,46,()->{if(!from.isEmpty()){to.add(snapshot());restore(from.removeLast());}});
        }
        var pane=g.pose();pane.pushMatrix();
        pane.translate(0,(float)(16*Math.exp((transition-System.currentTimeMillis())/64.)));
        switch(page){
            case 0->{
                for(int i=0;i<12;i++){
                    int k=i,x=324+i%4*213,y=89+i/4*151,a=0xff000000|accents[i],b=0xff000000|backgrounds[i];
                    btn("",x,y,196,135,i==theme,()->preset(k));
                    box(x+11,y+11,174,84,12,b);
                    box(x+23,y+23,17,17,8,a);
                    for(int j=0;j<2;j++){
                        box(x+23,y+51+j*14,17,5,2,0xff858585);
                        box(x+51+j*65,y+23,59,61,9,mix(b,j==0?a:0xff999999,j==0?.3:.12));
                        box(x+59+j*65,y+70,42,6,3,j==0?a:0xffaaaaaa);
                    }
                    mid(themes[i],x,y+115,196,theme==i?accent:ink);
                }
                txt("Мои стили",330,565);
                for(int i=0;i<4;i++){
                    int k=i,x=324+i*213;
                    btn("",x,588,196,134,false,()->{if(slots[k]==null||minecraft.hasShiftDown())slots[k]=code();else restore(slots[k]);});
                    icon(g,slots[i]==null?"plus":"star",x+80,621,36);
                    mid(slots[i]==null?"Сохранить":"Стиль "+(i+1),x,702,196,ink);
                }
                btn("Скопировать код",324,742,412,47,false,()->{minecraft.keyboardHandler.setClipboard(code());flash("Код скопирован");});
                btn("Вставить код",752,742,412,47,false,()->restore(minecraft.keyboardHandler.getClipboard()));
            }
            case 1->{
                for(int i=0;i<4;i++){int k=i,x=324+213*i;btn("",x,89,199,67,i==edit,()->edit=k);box(x+12,100,175,17,8,new int[]{accent,bg,card,ink}[i]);mid("Главный Фон Карточки Текст".split(" ")[i],x,136,199,i==edit?accent:ink);}
                picker(324,170,840,258);btn("Авто",750,475,414,38,false,()->preset(theme));
                for(int i=0;i<12;i++){int k=i;box(324+70*i,537,62,37,10,0xff000000|accents[i]);hit(324+70*i,537,62,37,()->color(0xff000000|accents[k]));}
                control("Карточки светлее фона",609,light,300,v->{light=v;card=mix(bg,ink,v/1000.);});
            }
            case 2->{
                for(int i=0;i<4;i++){int r=new int[]{0,6,18,36}[i],x=324+213*i;btn("",x,89,199,101,round==r,()->round=r);rounded(g,x+69,106,62,36,r,r==round?accent:DIM);mid("Прямые Чуть-чуть Обычные Круглые".split(" ")[i],x,165,199,ink);}
                box(324,207,840,406,20,card);
                control("Скругление углов",245,round*100/18,200,v->round=v*18/100);
                control("Толщина рамок",320,border,100,v->border=v);
                control("Заметность рамок",395,contrast,400,v->contrast=v);
                control("Тень вокруг окна",470,shadow,200,v->shadow=v);
                control("Размер меню",545,zoom,140,v->zoom=Math.max(70,v));
            }
            case 3->control("Непрозрачность окна",140,opacity,100,v->opacity=Math.max(20,v));
            case 4->{
                for(int i=0;i<9;i++){
                    int k=i,x=324+i%3*283,y=89+i/3*87;
                    boolean hover=hit(x,y,268,76,()->font=k);
                    float active=fade("font"+i,font==i),focus=fade("fontOver"+i,hover);
                    outline(g,x,y,268,76,Math.round(displayedRadius),mix(card,accent,.65*active),mix(mix(card,ink,.07*focus),accent,.12*active));
                    var face=Typeface.get(i,false);
                    face.draw(g,Typeface.names[i].replace(" MS",""),x+19,y+25,28,font==i?accent:ink,false,230);
                    face.draw(g,"Меч, лук, трезубец",x+19,y+52,19,DIM,false,233);
                }
                box(324,356,840,157,20,card);
                txt("Размер текста",352,393);mid(size+"%",1054,393,92,DIM);
                slider("textSize",352,424,778,size-85,35,v->size=85+v);
                symbol(g,"bold",366,474,22,ink);toggle("Весь текст жирный",394,474,736,6);
            }
            case 5->behavior();
            case 6->{
                label("Открыть мод",330,103,21,DIM,false,false,400);
                box(324,126,840,173,20,card);
                label("Меню Re-PackStudio",346,167,25,TEXT,false,false,460);
                label("Нажмите на плашку справа",346,196,20,DIM,false,false,460);
                boolean originalKey=TextureEditor.shortcut.isDefault();
                boolean over=hit(920,145,221,60,()->binding=true);
                box(920,152,221,60,17,0xff0c0c10);
                box(920,145,221,60,17,over?HOVER:0xff232428);
                label(binding?"Нажмите клавишу":originalKey?"Правый Ctrl":TextureEditor.shortcut.getTranslatedKeyMessage().getString(),1031,175,26,TEXT,true,true,202);
                boolean hover=!originalKey&&hit(346,229,795,51,()->bind(345,0));
                box(346,229,795,51,13,hover?HOVER:0xff232428);
                mid("←  Вернуть Правый Ctrl",346,254,795,originalKey?0xff535356:ink);
                label("Сразу меняется и в настройках управления Minecraft",330,329,21,DIM,false,false,825);
            }
        }
        pane.popMatrix();box(1192,22,354,622,22,card);label("Пример",1369,54,26,ink,true,true,300);
        preview(Variant.plain("netherite_sword"),190,208);mid("Обычный текст",1192,324,354,ink);
        for(int i=0;i<2;i++){int x=1215+i*160,k=i;btn("",x,350,145,123,sample==i,()->sample=k);item(i==0?"mace":"trident",x+72,391,46);mid(sample==i?"Выбрано":"Карточка",x,450,145,sample==i?accent:ink);}
        box(1192,660,354,185,22,card);toggle("Переключатель",1215,702,306,3);slider("example",1220,744,298,example,100,v->example=v);
        hit(1215,772,308,51,()->changed=System.currentTimeMillis());box(1215,772,308,51,16,mix(accent,-1,.18*fade("sample",inside(mx,my,1215,772,308,51))));mid("Кнопка",1215,797,308,0xff151515);
    }
    int light=40,sample;
    void bind(int key,int scan){
        TextureEditor.shortcut.setKey(com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(key,scan,0)));net.minecraft.client.KeyMapping.resetMapping();minecraft.options.save();binding=false;
    }
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){double x=event.x(),y=event.y();int button=event.button();
        if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||scale<=0)return false;
        mx=(int)((x-width*.5)/scale+784);my=(int)((y-height*.5)/scale+476);
        searching=hex=binding=false;
        if(quick&&!inside(mx,my,895,74,269,48)&&!inside(mx,my,1126,22,40,46)){quick=false;return true;}
        if(beginScroll())return true;
        for(var target:hits.reversed()){
            if(!inside(mx,my,target.x,target.y,target.w,target.h))continue;
            if(mode==2&&!(my<75&&mx>=1075)){undo.add(snapshot());redo.clear();}
            int oldMode=mode,oldPage=page,oldCat=cat,oldSub=sub,oldMat=mat;
            sound="click";target.fn.run();
            if(mode!=oldMode||page!=oldPage||cat!=oldCat)sound="page";
            else if(sub!=oldSub||mat!=oldMat)sound="tab";
            else if(drag!=null)sound="tick";
            else if(inspecting)sound=null;
            if(sound!=null)MenuSound.ui(sound);
            break;
        }
        return true;
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){double x=event.x(),y=event.y();int button=event.button();
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&drag!=null&&scale>0){
            mx=(int)((x-width*.5)/scale+784);
            my=(int)((y-height*.5)/scale+476);
            drag.run();
            return true;
        }
        if(inspecting){
            goalYaw+=(float)dx/scale*.014f;
            goalPitch=Math.clamp(goalPitch-(float)dy/scale*.014f,-1.56f,1.56f);
            lastDouble=0;
        }
        return true;
    }
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){int b=event.button();double x=event.x(),y=event.y();
        if(b!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;
        if(drag!=null&&scale>0){
            mx=(int)((x-width*.5)/scale+784);my=(int)((y-height*.5)/scale+476);
            drag.run();
        }
        draggingBar=0;drag=null;inspecting=false;return true;
    }
    public boolean mouseScrolled(double x,double y,double h,double v){
        if(scale<=0)return false;
        int ux=(int)((x-width*.5)/scale+784),uy=(int)((y-height*.5)/scale+476);
        if(drag!=null)return true;
        for(var target:hits)if(target.blocksWheel&&inside(ux,uy,target.x,target.y,target.w,target.h))return true;
        if(inside(ux,uy,1192,22,354,previewBottom-22)){
            goalYaw+=(float)((v!=0?v:h)*Math.PI/8);
            return true;
        }
        if(mode==2&&page==5&&inside(ux,uy,324,82,866,762)){
            if(ux<1192)behaviorScroll=Math.clamp(behaviorScroll-(int)Math.signum(v)*67,0,134);
            return true;
        }
        if(mode==2)return false;
        if(ux<303)scroll=Math.clamp(scroll-(int)Math.signum(v)*56,0,maxCategoryScroll());else if(ux<1192)offset-=(int)Math.signum(v);
        return true;
    }
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event){char ch=(char)event.codepoint();
        if(searching&&query.length()<32){query+=ch;offset=0;}
        if(hex&&Character.digit(ch,16)>=0){buffer+=ch;if(buffer.length()==6){color(0xff000000|Integer.parseInt(buffer,16));hex=false;}}
        return true;
    }
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event){int key=event.key(),scan=event.scancode(),mods=event.modifiers();
        if(quick&&key==256){quick=false;return true;}
        if(binding){if(key!=256&&key>=0)bind(key,scan);binding=false;return true;}
        if(searching||hex){
            if(key==259){if(hex&&!buffer.isEmpty())buffer=buffer.substring(0,buffer.length()-1);if(searching&&!query.isEmpty())query=query.substring(0,query.length()-1);}
            if(key==256||key==257){searching=hex=false;if(key==256)query="";}
            return true;
        }
        if(TextureEditor.shortcut.matches(event)){onClose();return true;}
        return super.keyPressed(event);
    }
}



