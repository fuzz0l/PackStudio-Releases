package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import local.textures.WorldTextures;

@Mixin(value=class_324.class,remap=false)
abstract class GrassMixin {
    @Inject(method="method_1697",at=@At("HEAD"),cancellable=true)
    private void packstudio$grass(class_2680 state,class_1920 world,class_2338 pos,int tint,CallbackInfoReturnable<Integer> ci){
        if(WorldTextures.grass&&state.method_26204()==class_2246.field_10219)ci.setReturnValue(WorldTextures.grassTint);
    }
}
