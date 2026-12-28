package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;
import local.textures.Equipment;
import local.textures.LiveTextures;

@Mixin(value=class_10197.class,remap=false)
abstract class EquipmentMixin {
    @Unique private class_2960 packstudio$skin;
    @Inject(method="method_64078",at=@At("HEAD"))
    private void packstudio$piece(class_10186.class_10190 layer,class_5321<class_10394> key,class_3879 model,class_1799 stack,
                                   class_4587 poses,class_4597 buffers,int light,class_2960 texture,CallbackInfo ci){
        packstudio$skin=Equipment.texture(stack);
    }
    @ModifyArg(method="method_64078",at=@At(value="INVOKE",target="Lnet/minecraft/class_1921;method_25448(Lnet/minecraft/class_2960;)Lnet/minecraft/class_1921;"),index=0)
    private class_2960 packstudio$texture(class_2960 original){return packstudio$skin==null?original:packstudio$skin;}
    @ModifyArg(method="method_64078",at=@At(value="INVOKE",target="Lnet/minecraft/class_918;method_27952(Lnet/minecraft/class_4597;Lnet/minecraft/class_1921;Z)Lnet/minecraft/class_4588;"),index=2)
    private boolean packstudio$foil(boolean enabled){return enabled&&LiveTextures.foil();}
    @Redirect(method="method_64078",at=@At(value="INVOKE",target="Lnet/minecraft/class_3879;method_62100(Lnet/minecraft/class_4587;Lnet/minecraft/class_4588;III)V"))
    private void packstudio$color(class_3879 model,class_4587 poses,class_4588 buffer,int light,int overlay,int color){
        model.method_62100(poses,buffer,light,overlay,packstudio$skin==null?color:-1);
    }
    @Inject(method="method_64078",at=@At(value="FIELD",target="Lnet/minecraft/class_9334;field_49607:Lnet/minecraft/class_9331;"),cancellable=true)
    private void packstudio$trim(CallbackInfo ci){if(Equipment.hideTrim())ci.cancel();}
}
