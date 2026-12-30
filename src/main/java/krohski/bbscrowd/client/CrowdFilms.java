package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdForm;
import mchorse.bbs_mod.api.client.events.FilmEditEvents;
import mchorse.bbs_mod.api.client.events.FilmEvents;
import mchorse.bbs_mod.api.client.events.FormPoseEvents;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Lets the crowds of a film know which film they are in, and when it changes. */
public class CrowdFilms
{
    private static final Set<CrowdFormRenderer> CROWDS = Collections.newSetFromMap(new WeakHashMap<>());

    public static void setup()
    {
        FilmEvents.CREATED.register(CrowdFilms::bind);
        FilmEvents.TICK_BEFORE.register((controller, ticks) -> bind(controller));
        FilmEvents.SHUTDOWN.register((controller) ->
        {
            for (CrowdFormRenderer crowd : CROWDS)
            {
                crowd.unbind(controller);
            }
        });

        FilmEditEvents.CHANGED.register((film, values, cause) ->
        {
            for (CrowdFormRenderer crowd : CROWDS)
            {
                if (crowd.getController() != null && crowd.getController().film == film)
                {
                    crowd.invalidate();
                }
            }
        });

        FormPoseEvents.ACTOR_BEFORE.register((context) ->
        {
            /* NPCs have shadows of their own, and there is nobody where the crowd itself stands */
            if (context.entity != null && context.entity.getForm() instanceof CrowdForm)
            {
                context.shadowRadius = 0F;
            }
        });
    }

    private static void bind(BaseFilmController controller)
    {
        if (controller.film == null)
        {
            return;
        }

        for (Replay replay : controller.film.replays.getList())
        {
            IEntity entity = controller.getEntities().get(replay.getId());

            if (entity != null && entity.getForm() instanceof CrowdForm form && FormUtilsClient.getRenderer(form) instanceof CrowdFormRenderer renderer)
            {
                CROWDS.add(renderer);
                renderer.bind(controller, replay, entity);
            }
        }
    }
}
