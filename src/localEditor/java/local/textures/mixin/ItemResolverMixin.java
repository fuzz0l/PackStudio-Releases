package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.LiveTextures;

@Mixin(value=class_10442.class,remap=false)
abstract class ItemResolverMixin {
    @ModifyVariable(method="method_65596",at=@At("STORE"),ordinal=0)
    private class_2960 packstudio$model(class_2960 original,class_10444 state,class_1799 stack,
                                       class_811 display,class_1937 world,class_1309 owner,int seed){
        return LiveTextures.model(original,stack);
    }

    @Inject(method="method_65598",at=@At("TAIL"))
    private void packstudio$replace(class_10444 state,class_1799 stack,class_811 display,boolean left,
                                    class_1937 world,class_1309 owner,int seed,CallbackInfo ci){
        LiveTextures.replace(state,stack);
    }
}
