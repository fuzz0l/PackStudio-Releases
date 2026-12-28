package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.WorldTextures;

@Mixin(value=class_775.class,remap=false)
abstract class FluidMixin {
    @Redirect(method="method_3347",at=@At(value="INVOKE",target="Lnet/minecraft/class_1163;method_4961(Lnet/minecraft/class_1920;Lnet/minecraft/class_2338;)I"))
    private int packstudio$water(class_1920 world,class_2338 pos){
        return WorldTextures.water?0xffffff:class_1163.method_4961(world,pos);
    }
}
