package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import local.textures.WorldTextures;

@Mixin(value=net.minecraft.client.color.block.BlockColors.class,remap=false)
abstract class GrassMixin {
    @Inject(method="getTintSource",at=@At("HEAD"),cancellable=true)
    private void packstudio$grass(net.minecraft.world.level.block.state.BlockState state,int tint,CallbackInfoReturnable<net.minecraft.client.color.block.BlockTintSource> ci){
        if(WorldTextures.grass&&state.getBlock()==net.minecraft.world.level.block.Blocks.GRASS_BLOCK)ci.setReturnValue(ignored->WorldTextures.grassTint);
    }
}
