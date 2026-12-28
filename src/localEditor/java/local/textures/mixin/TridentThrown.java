package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value=class_955.class,remap=false)
abstract class TridentThrown {
    @ModifyArg(method="method_4133",at=@At(value="INVOKE",target="Lnet/minecraft/class_613;method_23500(Lnet/minecraft/class_2960;)Lnet/minecraft/class_1921;"),index=0)
    private class_2960 packstudio$trident(class_2960 texture){return LiveTextures.trident(texture);}
}
