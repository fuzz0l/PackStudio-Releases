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
   @Unique private boolean cskins$customSky;
   @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
   private void cskins$sky(CallbackInfo ci) {
      cskins$customSky = SkyManager.render();
      if (cskins$customSky) ci.cancel();
   }
   @Inject(method = {"renderSunriseAndSunset", "renderSunMoonAndStars", "renderDarkDisc"}, at = @At("HEAD"), cancellable = true)
   private void cskins$hideVanillaSky(CallbackInfo ci) {
      if (cskins$customSky) ci.cancel();
   }
}
