package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=class_10444.class,remap=false)
public interface StateAccess {
    @Accessor("field_55340") class_10444.class_10446[] packstudio$layers();
    @Accessor("field_55339") int packstudio$count();
    @Accessor("field_55339") void packstudio$size(int size);
}
