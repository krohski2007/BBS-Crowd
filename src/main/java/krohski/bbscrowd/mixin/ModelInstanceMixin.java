package krohski.bbscrowd.mixin;

import krohski.bbscrowd.client.Batch;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.obj.shapes.ShapeKeys;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.framework.elements.utils.StencilMap;
import mchorse.bbs_mod.utils.colors.Color;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;
import java.util.function.Supplier;

/** Puts the models of a crowd together while it is being drawn. Optional: without this it only takes longer. */
@Mixin(value = ModelInstance.class, remap = false)
public class ModelInstanceMixin
{
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void bbscrowd$drawTogether(MatrixStack stack, Supplier<ShaderProgram> program, Color color, int light, int overlay, StencilMap stencilMap, ShapeKeys keys, Function<String, Link> textureResolver, CallbackInfo info)
    {
        if (stencilMap == null && Batch.add((ModelInstance) (Object) this, stack, program, color, light, overlay, keys))
        {
            info.cancel();
        }
    }
}
