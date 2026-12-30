package krohski.bbscrowd.mixin;

import krohski.bbscrowd.forms.CrowdForm;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.IEntity;
import net.minecraft.client.render.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BBS skips a replay when the space around it is off screen, but a crowd's NPCs can be a street
 * away from it. They get checked one by one instead. Optional: without this a crowd is only drawn
 * while the camera sees the place it is set up at.
 */
@Mixin(value = BaseFilmController.class, remap = false)
public class BaseFilmControllerMixin
{
    @Inject(method = "isCulled", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void bbscrowd$drawCrowds(Frustum frustum, Replay replay, IEntity entity, CallbackInfoReturnable<Boolean> info)
    {
        if (entity.getForm() instanceof CrowdForm)
        {
            info.setReturnValue(false);
        }
    }
}
