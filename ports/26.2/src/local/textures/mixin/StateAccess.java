package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=net.minecraft.client.renderer.item.ItemStackRenderState.class,remap=false)
public interface StateAccess {
    @Accessor("layers") net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState[] packstudio$layers();
    @Accessor("activeLayerCount") int packstudio$count();
    @Accessor("activeLayerCount") void packstudio$size(int size);
}
