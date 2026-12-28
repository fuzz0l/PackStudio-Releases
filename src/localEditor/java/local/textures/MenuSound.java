package local.textures;

import net.minecraft.*;

final class MenuSound {
    private static final String[] sets={"glass","wood","neon"};
    static final String[] labels={"Стекло","Дерево","Неон","Щелчок"};
    static boolean previewing;
    static int volume=100,theme;
    private static void play(class_2960 id,float pitch,float gain){
        if(volume==0)return;
        var sound=class_1109.method_4757(class_3414.method_47908(id),pitch,volume*.01f*gain);
        class_310.method_1551().method_1483().method_4873(sound);
    }
    static void ui(String event){
        if(!TextureScreen.flags[TextureScreen.MENU_SOUNDS])return;
        if(theme==3)play(class_2960.method_60655("minecraft","ui.button.click"),1,.45f);
        else play(StudioGui.id("ui."+sets[theme]+"."+event),1,.5f);
    }
    static void sample(int sub,String code){
        var target=code.isEmpty()?LiveTextures.mc(sub==0?"entity.player.attack.strong":"item.totem.use"):Cergif.id(code);
        previewing=true;
        try{play(target,1,.65f);}finally{previewing=false;}
    }
}
