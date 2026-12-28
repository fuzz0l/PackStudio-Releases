package local.textures.mixin;

import local.textures.LiveTextures;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=net.minecraft.client.gui.font.FontManager.class,remap=false)
abstract class FontMixin {
    @ModifyVariable(method="getFontSetRaw",at=@At("HEAD"),argsOnly=true)
    private net.minecraft.resources.Identifier packstudio$font(net.minecraft.resources.Identifier original){return LiveTextures.font(original);}
}
