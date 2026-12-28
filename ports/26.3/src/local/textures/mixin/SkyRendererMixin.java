package local.textures.mixin;
import local.textures.SkyManager;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
   @Inject(method="render",at=@At("HEAD"),cancellable=true)
   private void studioSky(CallbackInfo ci){if(SkyManager.render())ci.cancel();}
}
