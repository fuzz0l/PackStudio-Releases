package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.Function;
import local.textures.HudSkins;

@Mixin(value=class_332.class,remap=false)
abstract class HudMixin {
    @ModifyVariable(method="method_25293",at=@At("HEAD"),argsOnly=true,index=2)
    private class_2960 packstudio$inventory(class_2960 original){return HudSkins.background(original);}

    @Inject(method="method_52707",at=@At("HEAD"),cancellable=true)
    private void packstudio$sprite(Function<class_2960,class_1921> layer,class_2960 original,int x,int y,
                                  int w,int h,int color,CallbackInfo ci){
        class_2960 texture=HudSkins.sprite(original);
        if(texture==null)return;
        var gui=(class_332)(Object)this;
        gui.method_25293(class_1921::method_62277,texture,x,y,0,0,w,h,w,h,w,h,color);
        ci.cancel();
    }
    @Inject(method="method_52708",at=@At("HEAD"),cancellable=true)
    private void packstudio$progress(Function<class_2960,class_1921> layer,class_2960 original,int tw,int th,
                                    int u,int v,int x,int y,int w,int h,CallbackInfo ci){
        class_2960 texture=HudSkins.sprite(original);
        if(texture==null)return;
        var gui=(class_332)(Object)this;
        gui.method_25293(class_1921::method_62277,texture,x,y,u,v,w,h,w,h,tw,th,-1);
        ci.cancel();
    }
}
