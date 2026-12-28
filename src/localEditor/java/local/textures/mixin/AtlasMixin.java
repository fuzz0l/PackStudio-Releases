package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.gen.Accessor;
import local.textures.WorldTextures;

@Mixin(value=class_1059.class,remap=false)
public interface AtlasMixin {
    @Accessor("field_43115") int packstudio$levels();
}
