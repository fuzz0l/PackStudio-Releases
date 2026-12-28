package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=class_10444.class_10446.class,remap=false)
public interface LayerAccess {
    @Accessor("field_55346") class_1087 packstudio$model();
}
