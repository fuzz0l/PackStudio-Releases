package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ThrownTridentRenderer.class)
public class ThrownTridentRendererMixin {
   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/ThrownTridentRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/ThrownTridentRenderer;TRIDENT_LOCATION:Lnet/minecraft/resources/Identifier;")
   )
   private Identifier cskins$texture() {
      return LiveTextures.trident(ThrownTridentRenderer.TRIDENT_LOCATION);
   }
}
