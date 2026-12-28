package local.textures;

import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;

public final class ClientSmoke implements ClientModInitializer {
    private int tick,loadingTicks;
    private int worldTicks;
    private TextureScreen editor;
    private final List<Skin> choices=new ArrayList<>();
    private final List<class_1799> stacks=new ArrayList<>();
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void shot(class_310 client,String name){
        try(var img=class_318.method_1663(client.method_1522())){
            img.method_4314(Path.of(name+".png"));
        }catch(Exception e){throw new AssertionError(e);}
    }
    private static boolean custom(class_1799 stack){
        var model=LiveTextures.model(LiveTextures.mc(LiveTextures.itemId(stack)),stack);
        return Cergif.NS.equals(model.method_12836())||LiveTextures.mesh(stack)!=null;
    }
    private void checkSound(String event,String expected){
        var manager=class_310.method_1551().method_1483();
        var original=LiveTextures.mc(event);
        var target=expected==null?original:Cergif.id(expected);
        var instance=class_1109.method_4757(class_3414.method_47908(original),1,1);
        var resolved=instance.method_4783(manager);
        check(resolved!=null&&resolved==manager.method_4869(target),"sound "+event);
    }
    private void dismissNotice(class_310 client,boolean skip){
        var notice=(Updates.Notice)client.field_1755;
        var window=client.method_22683();
        double x=window.method_4486()*.5+((skip?316:96)-Updates.Notice.W*.5)*notice.scale;
        double y=window.method_4502()*.5+(notice.height()*.5-58)*notice.scale;
        check(notice.method_25402(x,y,0),"notice dismissal button");
        check(client.field_1755==notice.previous,"notice closed");
        check(Updates.ignored(notice.release.getProperty("version"))==skip,"update reminder preference");
    }
    private void drag(int x,int from,int to){
        double px=editor.g.method_51421()*.5+(x-784)*editor.scale;
        double py=editor.g.method_51443()*.5+(from-476)*editor.scale;
        double end=editor.g.method_51443()*.5+(to-476)*editor.scale;
        check(editor.method_25402(px,py,0),"scroll press");
        check(editor.draggingBar!=0,"scroll acquired");
        check(editor.method_25403(px,end,0,0,end-py),"scroll drag");
        editor.method_25406(px,end,0);
        check(editor.draggingBar==0,"scroll release");
    }
    private void clickApply(){
        // Use the same card and button actions as actual mouse clicks.
        editor.hits.stream().filter(t->t.x()==324+4*171&&t.w()==157).findFirst().orElseThrow().fn().run();
        editor.hits.stream().filter(t->t.x()==1352&&t.y()==795).findFirst().orElseThrow().fn().run();
    }
    private void prepare(){
        check(custom(editor.stack("netherite_sword")),"apply button");
        try{
            var saved=new Properties();
            try(var in=Files.newBufferedReader(Path.of("config","packstudio.properties"))){saved.load(in);}
            check(Skin.parse(saved.getProperty("netherite_sword")).equals(LiveTextures.saved("netherite_sword")),"persist equipped texture");
        }catch(Exception e){throw new AssertionError(e);}
        editor.hits.stream().filter(t->t.x()==1192&&t.y()==795).findFirst().orElseThrow().fn().run();
        check(!custom(editor.stack("netherite_sword")),"reset button");
        int total=0;
        for(int cat=0;cat<=18;cat++){
            for(int sub=0;sub<TextureScreen.items[cat].split(" ").length;sub++){
                var labels=Catalog.names(cat,sub);
                check(!labels.isEmpty()&&new HashSet<>(labels).size()==labels.size(),"catalog "+cat+"/"+sub);
                total+=labels.size();
                if(labels.size()==1)continue;
                int index=cat==2?2:1;
                if(cat==0&&sub==0)index=labels.indexOf(labels.stream().filter(n->n.startsWith("Sekai · ")).findFirst().orElseThrow());
                if(cat==5)index=sub==8?sub+1:labels.indexOf(Catalog.GLITCH);
                Skin skin=new Skin(cat,sub,0,labels.get(index),0xff77bcfd,0xff816546,0xff664499,cat==0&&sub==2?25:0);
                check(Skin.parse(skin.save()).equals(skin),"saved "+skin);
                choices.add(skin);
            }
        }
        check(LiveTextures.apply(choices,false),"apply");
        System.out.println("[PackStudio test] "+total+" options in "+choices.size()+" groups");
        for(String id:"netherite_sword diamond_sword netherite_pickaxe mace shield bow trident netherite_chestplate elytra golden_apple golden_carrot ender_pearl tnt obsidian grass_block".split(" "))
            stacks.add(editor.stack(id));
        check(custom(stacks.get(0))&&!custom(stacks.get(1)),"material isolation");
        check(LiveTextures.mesh(editor.stack("netherite_axe"))!=null,"transparent tool");
        for(String id:"netherite_pickaxe netherite_hoe netherite_shovel bow crossbow fishing_rod".split(" "))
            check(LiveTextures.model(LiveTextures.mc(id),editor.stack(id)).method_12832().startsWith("prism/"),id);
        for(String id:TextureScreen.items[4].split(" "))check(custom(editor.stack(id)),"misc "+id);
        for(String id:"blue green pink purple red white yellow".split(" ")){
            check(HudSkins.sprite(LiveTextures.mc("boss_bar/"+id+"_progress"))!=null,"boss palette "+id);
        }
        check(Equipment.texture(stacks.get(7))!=null,"armor");
        check(LiveTextures.outlineColor(-1)==0xff808080,"gray outline");
        checkSound("entity.player.attack.strong","crit/c01");
        checkSound("entity.player.attack.crit","crit/c01");
        checkSound("item.totem.use","sound/t01");
        checkSound("block.stone.break",null);
        check(LiveTextures.trident(LiveTextures.mc("textures/entity/trident.png")).method_12836().equals(Cergif.NS),"trident");
        for(int i=0;i<9;i++){
            var stack=editor.stack("totem_of_undying");
            stack.method_57379(class_9334.field_49637,new class_9280(List.of((float)i),List.of(),List.of(),List.of()));
            check(LiveTextures.talisman(stack)==new int[]{8,7,4,3,6,2,0,1,5}[i],"CMD "+i);
            check(custom(stack),"talisman "+i);
            if(i>0)check(LiveTextures.model(LiveTextures.mc("totem_of_undying"),stack).equals(Cergif.id("totem/glitchcore/"+i)),"Glitchcore CMD "+i);
            stacks.add(stack);
        }
        for(int pack=0;pack<Catalog.PACK_IDS.length;pack++){
            var skins=new ArrayList<Skin>();
            for(int sub=0;sub<8;sub++)skins.add(new Skin(5,sub,0,Catalog.PACK_NAMES[pack],0,0,0,0));
            check(LiveTextures.apply(skins,false),"apply indication");
            for(int cmd=1;cmd<=8;cmd++){
                var test=editor.stack("totem_of_undying");
                test.method_57379(class_9334.field_49637,new class_9280(List.of((float)cmd),List.of(),List.of(),List.of()));
                var expected=Cergif.id("totem/indications/"+Catalog.PACK_IDS[pack]+"/"+cmd);
                check(LiveTextures.model(LiveTextures.mc("totem_of_undying"),test).equals(expected),expected.toString());
            }
        }
        check(LiveTextures.apply(choices,false),"restore choices");
        for(int i=0;i<7;i++){
            var stack=editor.stack("splash_potion");
            stack.method_57379(class_9334.field_49651,new class_1844(Optional.empty(),Optional.of(Variant.potions[i]),List.of(),Optional.empty()));
            check(LiveTextures.potion(stack)==i,"color "+i);
            check(custom(stack),"potion "+i);
            stacks.add(stack);
        }
    }
    private class Sheet extends class_437 {
        Sheet(){super(class_2561.method_43470("PackStudio smoke"));}
        public void method_25420(class_332 g,int x,int y,float d){}
        public void method_25394(class_332 g,int mx,int my,float delta){
            int w=g.method_51421();
            g.method_25294(0,0,w,g.method_51443(),0xff4b5061);
            var p=g.method_51448();p.method_22903();
            float s=w/220f;
            p.method_22905(s,s,s);
            for(int i=0;i<stacks.size();i++)g.method_51427(stacks.get(i),5+(i%10)*21,5+(i/10)*21);
            g.method_52706(class_1921::method_62277,LiveTextures.mc("hud/crosshair"),37,76,15,15);
            g.method_52706(class_1921::method_62277,LiveTextures.mc("hud/hotbar"),18,102,182,22);
            g.method_52706(class_1921::method_62277,LiveTextures.mc("hud/hotbar_selection"),38,101,24,23);
            g.method_52706(class_1921::method_62277,LiveTextures.mc("boss_bar/pink_background"),18,94,182,5);
            g.method_52708(class_1921::method_62277,LiveTextures.mc("boss_bar/pink_progress"),182,5,0,0,18,94,115,5);
            g.method_52706(class_1921::method_62277,LiveTextures.mc("hud/food_full"),61,79,9,9);
            p.method_22909();
        }
    }
    private void imported(){
        for(int cat=0;cat<=19;cat++){
            for(int sub=0;sub<Catalog.items[cat].split(" ").length;sub++){
                final int category=cat,part=sub;
                Catalog.names(cat,sub).stream().filter(n->n.startsWith(Cergif.PREFIX)).findFirst()
                    .ifPresent(n->choices.add(new Skin(category,part,0,n,0,0,0,0)));
            }
        }
        check(LiveTextures.apply(choices,false),"apply Cergif");
        check(LiveTextures.model(LiveTextures.mc("netherite_sword"),stacks.getFirst()).method_12836().equals(Cergif.NS),"Cergif item");
        check(Equipment.texture(stacks.get(7)).method_12836().equals(Cergif.NS),"Cergif armor");
        check(LiveTextures.font(LiveTextures.mc("default")).method_12836().equals(Cergif.NS),"Cergif font");
        String katana=Catalog.names(0,0).stream().filter(n->n.startsWith("MawGram · katana")).findFirst().orElseThrow();
        Skin sword=new Skin(0,0,0,katana,0,0,0,0);
        String sky=Catalog.names(11,0).stream().filter(n->n.startsWith("MawGram · Dark Heart")).findFirst().orElseThrow();
        choices.add(new Skin(11,0,0,sky,0,0,0,0));
        choices.add(sword);
        check(LiveTextures.apply(List.of(sword),false),"custom sword");
        editor.selected=sword.name();
    }
    private void show(int category,int part,int index){
        editor.cat=category;editor.sub=part;editor.mat=0;
        editor.scroll=category>=14?editor.maxCategoryScroll():category==8?300:0;
        editor.smoothSide=editor.scroll;
        editor.offset=0;editor.smoothGrid=0;
        editor.selected=Catalog.names(category,part).get(index);
    }
    private void stateSmoke(class_310 client,String phase){
        if(tick==0&&(client.method_18506()!=null||!(client.field_1755 instanceof class_442)))return;
        if(++tick!=4)return;
        String label=Catalog.names(0,1).get(1);
        Skin choice=new Skin(0,1,0,label,0,0,0,0);
        if(phase.equals("write")){
            editor=new TextureScreen(client.field_1755);
            client.method_1507(editor);
            show(0,1,1);
            editor.scroll=170;
            editor.offset=3;
            check(LiveTextures.apply(List.of(choice),false),"write texture");
            editor.method_25419();
            System.out.println("[PackStudio persistence] WRITE PASS");
        }else{
            check(choice.equals(LiveTextures.saved(choice.key())),"texture restored after restart");
            editor=new TextureScreen(client.field_1755);
            check(editor.cat==0&&editor.sub==1&&editor.selected.equals(label),"selection restored after restart");
            check(editor.scroll==170&&editor.offset==3,"scroll restored after restart");
            check(custom(editor.stack("netherite_pickaxe")),"texture active after restart");
            System.out.println("[PackStudio persistence] READ PASS");
        }
        client.method_1592();
    }
    @Override public void onInitializeClient(){
        String phase=System.getProperty("packstudio.stateSmoke","");
        if(!phase.isEmpty()){
            ClientTickEvents.END_CLIENT_TICK.register(client->stateSmoke(client,phase));
            return;
        }
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.method_18506()!=null||tick==0&&!(client.field_1755 instanceof class_442))return;
            if(tick==29&&client.field_1755 instanceof ApplyScreen){
                if(++loadingTicks==7)shot(client,"badge");
                if(loadingTicks==27)shot(client,"loading");
                return;
            }
            if(tick==29&&client.field_1755!=editor){client.method_1507(editor);return;}
            switch(++tick){
                case 2->{
                    Properties p=new Properties();
                    p.setProperty("version","9998.0.0+1.21.4");
                    p.setProperty("notes","Проверка обновлений при запуске. Вынос текстур в отдельный архив. Сохранение настроек.");
                    client.method_1507(new Updates.Notice(client.field_1755,p));
                }
                case 8->{
                    shot(client,"notice");
                    TextureScreen.accent=0xff809cff;TextureScreen.bg=0xff121728;TextureScreen.card=0xff1a2035;
                }
                case 9->{
                    dismissNotice(client,false);
                    var p=new Properties();
                    p.setProperty("version","9999.0.0+1.21.4");
                    p.setProperty("notes","Тест пропуска версии.");
                    client.method_1507(new Updates.Notice(client.field_1755,p));
                }
                case 14->{
                    shot(client,"midnight");
                    TextureScreen.accent=0xffff922b;TextureScreen.bg=0xff131417;TextureScreen.card=0xff18191c;
                    dismissNotice(client,true);
                    TextureScreen.savedCat=TextureScreen.savedMode=TextureScreen.savedScroll=0;
                    TextureScreen.savedSubs[0]=TextureScreen.savedMats[0]=0;
                    TextureScreen.savedOffsets.clear();TextureScreen.savedQuery="";
                    editor=new TextureScreen(client.field_1755);client.method_1507(editor);
                }
                case 20->{
                    drag(287,185,704);
                    check(editor.scroll==editor.maxCategoryScroll(),"sidebar drag to bottom");
                    drag(1183,287,760);
                    check(editor.offset>30,"grid drag");
                }
                case 22->{
                    int row=editor.offset,side=editor.scroll;
                    var parent=editor.previous;
                    client.method_1507(parent);
                    LiveTextures.loadState();
                    editor=new TextureScreen(parent);
                    check(editor.offset==row&&editor.scroll==side,"restore saved navigation");
                    client.method_1507(editor);
                }
                case 26->{
                    drag(287,694,174);
                    drag(1183,765,275);
                    check(editor.scroll==0&&editor.offset==0,"drag back to first row");
                }
                case 29->{clickApply();}
                case 30->{shot(client,"catalog");prepare();client.method_1507(new Sheet());}
                case 54->{shot(client,"applied");TextureScreen.flags[0]=false;LiveTextures.settings();}
                case 73->{
                    shot(client,"off");
                    check(!custom(stacks.get(0)),"off");
                    check(LiveTextures.outlineColor(0x12ab34)==0x12ab34,"restore original outline");
                    checkSound("item.totem.use",null);
                    checkSound("entity.player.attack.strong",null);
                    TextureScreen.flags[0]=true;LiveTextures.settings();
                    check(custom(stacks.get(0)),"on");
                    check(LiveTextures.apply(choices,true),"clear");
                    check(!custom(stacks.get(0))&&Equipment.texture(stacks.get(7))==null,"reset");
                }
                case 93->{
                    shot(client,"reset");
                    imported();
                    client.method_1507(editor);
                }
                case 104->{editor.offset=9;editor.smoothGrid=9;editor.selected=Catalog.names(0,0).get(46);}
                case 114->{
                    shot(client,"cergif");
                    editor.cat=18;editor.offset=0;editor.selected=Catalog.names(18,0).get(1);
                }
                case 134->{
                    shot(client,"crosshairs");
                    show(0,1,1);
                }
                case 155->{shot(client,"tools");show(4,2,2);}
                case 175->{shot(client,"misc");show(5,3,11);}
                case 195->{
                    shot(client,"talismans");
                    editor.hits.stream().filter(t->t.x()==330+2*(834/9)&&t.y()==95).findFirst().orElseThrow().fn().run();
                    check(editor.sub==7,"talisman visual order");
                    show(16,0,1);
                }
                case 215->{shot(client,"hotbar");show(17,0,2);}
                case 235->{shot(client,"bossbar");show(6,0,1);}
                case 255->{shot(client,"tnt");show(7,0,1);}
                case 275->{
                    shot(client,"water");show(8,0,1);
                }
                case 295->{
                    shot(client,"hits");
                    editor.hits.stream().filter(t->t.x()==747&&t.y()==95).findFirst().orElseThrow().fn().run();
                    check(editor.sub==1,"totem sound tab");
                }
                case 315->{shot(client,"pops");show(14,0,1);}
                case 335->{
                    shot(client,"glow");
                    check(editor.hits.stream().anyMatch(t->t.x()==33&&t.y()==651&&t.h()==51),"last navigation entry clipped");
                    show(19,0,1);
                }
                case 355->{
                    shot(client,"fonts");
                    var directory=Path.of("saves","PackStudioSmoke");
                    if(Files.isDirectory(directory))
                        client.method_41735().method_57784("PackStudioSmoke",()->{throw new AssertionError("Opening smoke world");});
                    else client.method_41735().method_41895("PackStudioSmoke",MinecraftServer.field_17704,
                            class_5285.method_64223(),class_5317::method_64225,client.field_1755);
                }
            }
            if(tick>355&&client.field_1724!=null&&client.field_1687!=null&&client.method_1576()!=null){
                var player=client.field_1724;
                if(worldTicks>=44&&worldTicks<72){
                    client.field_1690.field_1894.method_23481(true);
                    player.method_36456(player.method_36454()+(worldTicks<58?6:-6));
                }
                switch(++worldTicks){
                    case 30->{
                        check(LiveTextures.apply(choices,false),"apply in world");
                        player.method_36457(-12);
                        player.method_5673(class_1304.field_6173,editor.stack("netherite_sword"));
                        player.method_5673(class_1304.field_6171,stacks.get(19));
                        player.method_5673(class_1304.field_6169,editor.stack("netherite_helmet"));
                        player.method_5673(class_1304.field_6174,editor.stack("netherite_chestplate"));
                        player.method_5673(class_1304.field_6172,editor.stack("netherite_leggings"));
                        player.method_5673(class_1304.field_6166,editor.stack("netherite_boots"));
                    }
                    case 53->shot(client,"walk-right");
                    case 67->shot(client,"walk-left");
                    case 72->{client.field_1690.field_1894.method_23481(false);
                        player.method_5673(class_1304.field_6173,editor.stack("mace"));}
                    case 79->shot(client,"world");
                    case 80->player.method_5673(class_1304.field_6173,editor.stack("trident"));
                    case 86->shot(client,"trident");
                    case 88->player.method_5673(class_1304.field_6173,editor.stack("netherite_axe"));
                    case 99->{shot(client,"axe");client.method_1507(new class_490(player));}
                    case 110->{shot(client,"inventory");client.method_1507(null);LiveTextures.apply(choices,true);}
                    case 114->{
                        player.method_36456(0);
                        player.method_36457(8);
                        var stand=new class_1531(client.field_1687,player.method_23317(),player.method_23318(),player.method_23321()+4){
                            {method_5729(6,true);}
                        };
                        client.field_1687.method_53875(stand);
                        check(stand.method_5851(),"glowing fixture");
                        check(LiveTextures.apply(List.of(new Skin(14,0,0,"Cergif · Серое",0,0,0,0)),false),"gray");
                    }
                    case 128->{
                        shot(client,"outline-gray");
                        check(LiveTextures.apply(List.of(new Skin(14,0,0,"Cergif · Красное",0,0,0,0)),false),"red");
                    }
                    case 139->{
                        shot(client,"outline-red");
                        check(LiveTextures.apply(List.of(new Skin(14,0,0,"Выкл",0,0,0,0)),true),"reset outline");
                    }
                    case 151->shot(client,"outline-default");
                    case 154->{System.out.println("[PackStudio test] PASS");client.method_1592();}
                }
            }
        });
    }
}
