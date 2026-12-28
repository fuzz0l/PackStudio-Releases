package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import local.textures.LiveTextures;

@Mixin(value=net.minecraft.client.renderer.item.ItemModelResolver.class,remap=false)
abstract class ItemResolverMixin {
    @ModifyVariable(method="appendItemLayers",at=@At("STORE"),ordinal=0)
    private net.minecraft.resources.Identifier packstudio$model(net.minecraft.resources.Identifier original,net.minecraft.client.renderer.item.ItemStackRenderState state,net.minecraft.world.item.ItemStack stack,
                                       net.minecraft.world.item.ItemDisplayContext display,net.minecraft.world.level.Level world,net.minecraft.world.entity.ItemOwner owner,int seed){
        return LiveTextures.model(original,stack);
    }

    @Inject(method="updateForTopItem",at=@At("TAIL"))
    private void packstudio$replace(net.minecraft.client.renderer.item.ItemStackRenderState state,net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext display,
                                    net.minecraft.world.level.Level world,net.minecraft.world.entity.ItemOwner owner,int seed,CallbackInfo ci){
        LiveTextures.replace(state,stack);
    }
}
