package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.WorldTextures;

@Mixin(value=class_9975.class,remap=false)
abstract class SkyMixin {
    @Inject(method="method_62307",at=@At("HEAD"))
    private void packstudio$sky(class_4587 poses,class_4597.class_4598 buffers,float time,int moon,float rain,
                               float stars,class_9958 fog,CallbackInfo ci){
        WorldTextures.sky(poses,buffers);
    }
}
