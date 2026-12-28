package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.WorldTextures;

@Mixin(value=class_1059.class,remap=false)
abstract class AnimationMixin {
    @Inject(method="method_4612",at=@At("TAIL"))
    private void packstudio$frames(CallbackInfo ci){WorldTextures.animate((class_1059)(Object)this);}
}
