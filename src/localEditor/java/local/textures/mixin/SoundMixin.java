package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value=class_1102.class,remap=false)
abstract class SoundMixin {
    // Replace only the resolved sound. Preserve coordinates, attenuation, volume and pitch.
    @ModifyArg(method="method_4783",at=@At(value="INVOKE",target="Lnet/minecraft/class_1144;method_4869(Lnet/minecraft/class_2960;)Lnet/minecraft/class_1146;"),index=0)
    private class_2960 packstudio$sound(class_2960 id){return LiveTextures.sound(id);}
}
