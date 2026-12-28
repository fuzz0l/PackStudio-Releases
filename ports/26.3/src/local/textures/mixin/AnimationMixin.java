package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.WorldTextures;

@Mixin(value=net.minecraft.client.renderer.texture.TextureAtlas.class,remap=false)
abstract class AnimationMixin {
    @Inject(method="cycleAnimationFrames",at=@At("TAIL"))
    private void packstudio$frames(CallbackInfo ci){WorldTextures.animate((net.minecraft.client.renderer.texture.TextureAtlas)(Object)this);}
}
