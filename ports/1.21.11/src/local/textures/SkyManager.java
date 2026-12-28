package local.textures;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SkyManager {
   private static String loadedId = "";
   private static CubeMap cube;
   private static boolean broken = false;
   public static boolean drawingInWorld = false;
   private static final Matrix4f VIEW = new Matrix4f();
   private static String fogFor = "";
   private static Vector3f fog = null;

   public static Matrix4f worldView() {
      return new Matrix4f(VIEW);
   }

   private SkyManager() {
   }

   public static boolean render() {
      String id = selection;
      if (id != null && !id.isEmpty() && !broken) {
         try {
            Minecraft mc = Minecraft.getInstance();
            if (!id.equals(loadedId) || cube == null) {
               if (cube != null) {
                  cube.close();
               }

               cube = new CubeMap(Identifier.fromNamespaceAndPath("packstudio_cergif", "textures/" + id + "/panorama"));
               Identifier loc = Identifier.fromNamespaceAndPath("packstudio_cergif", "textures/" + id + "/panorama");
               mc.getTextureManager().registerAndLoad(loc, new CubeMapTexture(loc));
               loadedId = id;
            }

            VIEW.set(RenderSystem.getModelViewMatrix()).rotateX((float) Math.PI);
            drawingInWorld = true;

            try {
               cube.render(mc, 0.0F, 0.0F);
            } finally {
               drawingInWorld = false;
            }

            return true;
         } catch (Throwable var7) {
            broken = true;
            var7.printStackTrace();
            return false;
         }
      } else {
         return false;
      }
   }

   static String selection="";
}
