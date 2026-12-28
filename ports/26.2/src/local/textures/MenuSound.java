package local.textures;

import net.minecraft.*;

final class MenuSound {
    private static final String[] sets={"glass","wood","neon"};
    static final String[] labels={"Стекло","Дерево","Неон","Щелчок"};
    static boolean previewing;
    static int volume=100,theme;
    private static void play(net.minecraft.resources.Identifier id,float pitch,float gain){
        if(volume==0)return;
        var sound=net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id),pitch,volume*.01f*gain);
        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(sound);
    }
    static void ui(String event){
        if(!TextureScreen.flags[TextureScreen.MENU_SOUNDS])return;
        if(theme==3)play(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft","ui.button.click"),1,.45f);
        else play(StudioGui.id("ui."+sets[theme]+"."+event),1,.5f);
    }
    static void sample(int sub,String code){
        var target=code.isEmpty()?LiveTextures.mc(sub==0?"entity.player.attack.strong":"item.totem.use"):Cergif.id(code);
        previewing=true;
        try{play(target,1,.65f);}finally{previewing=false;}
    }
}
