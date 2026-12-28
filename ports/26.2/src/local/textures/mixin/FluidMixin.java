package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.WorldTextures;

@Mixin(net.minecraft.client.renderer.BiomeColors.class)
abstract class FluidMixin {
    @Inject(method="getAverageWaterColor",at=@At("HEAD"),cancellable=true)
    private static void packstudio$water(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> ci){
        if(WorldTextures.water)ci.setReturnValue(0xffffff);
    }
}
