package local.textures.mixin;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import local.textures.SkyManager;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.DynamicUniforms;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
@Mixin(CubeMap.class)
public class CubeMapMixin {
   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setProjectionMatrix(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lcom/mojang/blaze3d/ProjectionType;)V"))
   private void cskins$projection(GpuBufferSlice slice, ProjectionType type) {
      if (!SkyManager.drawingInWorld) RenderSystem.setProjectionMatrix(slice, type);
   }
   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/DynamicUniforms;writeTransform(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
   private GpuBufferSlice cskins$rotation(DynamicUniforms uniforms, Matrix4fc model, Vector4fc color, Vector3fc offset, Matrix4fc texture) {
      return uniforms.writeTransform(SkyManager.drawingInWorld ? SkyManager.worldView() : model, color, offset, texture);
   }
}
