package local.textures.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Unique;
import local.textures.Equipment;
import local.textures.LiveTextures;

@Mixin(value=net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer.class,remap=false)
abstract class EquipmentMixin {
    @Unique private net.minecraft.resources.Identifier packstudio$skin;
    @Inject(method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",at=@At("HEAD"))
    private void packstudio$piece(net.minecraft.client.resources.model.EquipmentClientInfo.LayerType type,net.minecraft.resources.ResourceKey<?> key,net.minecraft.client.model.Model<?> model,Object state,net.minecraft.world.item.ItemStack stack,com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector collector,int light,net.minecraft.resources.Identifier tex,int outline,int order,CallbackInfo ci){
        packstudio$skin=Equipment.texture(stack);
    }
    @ModifyArg(method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"),index=0)
    private net.minecraft.resources.Identifier packstudio$texture(net.minecraft.resources.Identifier original){return packstudio$skin==null?original:packstudio$skin;}
    @ModifyArg(method="renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"),index=0)
    private net.minecraft.resources.Identifier packstudio$glint(net.minecraft.resources.Identifier original){return packstudio$skin==null?original:packstudio$skin;}
}
