package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.Function;
import local.textures.HudSkins;

@Mixin(value=net.minecraft.client.gui.GuiGraphicsExtractor.class,remap=false)
abstract class HudMixin {
    @ModifyVariable(method="blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",at=@At("HEAD"),argsOnly=true,index=2)
    private net.minecraft.resources.Identifier packstudio$inventory(net.minecraft.resources.Identifier original){return HudSkins.background(original);}

    @Inject(method="blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",at=@At("HEAD"),cancellable=true)
    private void packstudio$sprite(com.mojang.renderpearl.api.pipeline.RenderPipeline layer,net.minecraft.resources.Identifier original,int x,int y,
                                  int w,int h,int color,CallbackInfo ci){
        net.minecraft.resources.Identifier texture=HudSkins.sprite(original);
        if(texture==null)return;
        var gui=(net.minecraft.client.gui.GuiGraphicsExtractor)(Object)this;
        gui.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,texture,x,y,0,0,w,h,w,h,w,h,color);
        ci.cancel();
    }
    @Inject(method="blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V",at=@At("HEAD"),cancellable=true)
    private void packstudio$progress(com.mojang.renderpearl.api.pipeline.RenderPipeline layer,net.minecraft.resources.Identifier original,int tw,int th,
                                    int u,int v,int x,int y,int w,int h,CallbackInfo ci){
        net.minecraft.resources.Identifier texture=HudSkins.sprite(original);
        if(texture==null)return;
        var gui=(net.minecraft.client.gui.GuiGraphicsExtractor)(Object)this;
        gui.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,texture,x,y,u,v,w,h,w,h,tw,th,-1);
        ci.cancel();
    }
}
