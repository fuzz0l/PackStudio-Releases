package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=class_327.class,remap=false)
abstract class FontMixin {
    @ModifyVariable(method="method_27526",at=@At("HEAD"),argsOnly=true)
    private class_2960 packstudio$font(class_2960 original){return LiveTextures.font(original);}
}
