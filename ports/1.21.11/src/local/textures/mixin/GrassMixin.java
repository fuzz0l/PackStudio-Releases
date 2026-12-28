package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import local.textures.WorldTextures;

@Mixin(value=net.minecraft.client.color.block.BlockColors.class,remap=true)
abstract class GrassMixin {
    @Inject(method="getColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;I)I",at=@At("HEAD"),cancellable=true)
    private void packstudio$grass(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.level.BlockAndTintGetter world,net.minecraft.core.BlockPos pos,int tint,CallbackInfoReturnable<Integer> ci){
        if(WorldTextures.grass&&state.getBlock()==net.minecraft.world.level.block.Blocks.GRASS_BLOCK)ci.setReturnValue(WorldTextures.grassTint);
    }
}
