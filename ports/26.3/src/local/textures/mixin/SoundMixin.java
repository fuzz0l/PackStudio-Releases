package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value=net.minecraft.client.resources.sounds.AbstractSoundInstance.class,remap=false)
abstract class SoundMixin {
    // Replace only the resolved sound. Preserve coordinates, attenuation, volume and pitch.
    @ModifyArg(method="getOrResolve",at=@At(value="INVOKE",target="Lnet/minecraft/client/sounds/SoundManager;getSoundEvent(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/sounds/WeighedSoundEvents;"),index=0)
    private net.minecraft.resources.Identifier packstudio$sound(net.minecraft.resources.Identifier id){return LiveTextures.sound(id);}
}
