package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=class_761.class,remap=false)
abstract class OutlineMixin {
    // This branch runs only when Minecraft has already chosen the outline buffer.
    @Redirect(method="method_62207",at=@At(value="INVOKE",target="Lnet/minecraft/class_1297;method_22861()I"))
    private int packstudio$outline(class_1297 entity){
        return LiveTextures.outlineColor(entity.method_22861());
    }
}
