package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.sim.CrowdInput;
import mchorse.bbs_mod.api.client.events.FilmEditEvents;
import mchorse.bbs_mod.api.client.events.FilmEvents;
import mchorse.bbs_mod.api.client.events.FormPoseEvents;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Lets the crowds of a film know which film they are in, and when it changes. */
public class CrowdFilms
{
    private static final Set<CrowdFormRenderer> CROWDS = Collections.newSetFromMap(new WeakHashMap<>());

    private static final Map<BaseFilmController, CrowdStage> STAGES = new WeakHashMap<>();

    /** The crowds that go together with this one, or null when it keeps to itself. */
    public static CrowdStage getStage(CrowdFormRenderer crowd)
    {
        BaseFilmController controller = crowd.getController();

        if (!mingles(crowd, controller)) return null;

        List<CrowdFormRenderer> crowds = new ArrayList<>();

        /* In the order of the film, so it's the same every time */
        for (Replay replay : controller.film.replays.getList())
        {
            IEntity entity = controller.getEntities().get(replay.getId());

            if (entity != null && entity.getForm() instanceof CrowdForm form && FormUtilsClient.getRenderer(form) instanceof CrowdFormRenderer renderer && mingles(renderer, controller))
            {
                crowds.add(renderer);
            }
        }

        if (crowds.size() < 2 || !crowds.contains(crowd)) return null;

        CrowdStage stage = STAGES.get(controller);

        if (stage == null || !stage.crowds.equals(crowds))
        {
            stage = new CrowdStage(crowds);
            STAGES.put(controller, stage);
        }

        return stage;
    }

    private static boolean mingles(CrowdFormRenderer crowd, BaseFilmController controller)
    {
        Replay replay = crowd.getReplay();

        /* A looping replay has a time of its own */
        return replay != null
            && crowd.getController() == controller
            && replay.form.get() instanceof CrowdForm form
            && form.mingle.get() != CrowdInput.MINGLE_OFF
            && replay.looping.get() <= 0
            && replay.enabled.get()
            && !replay.relative.get()
            && crowd.getActor() != null
            && crowd.getActor().getWorld() != null
            && !crowd.getForm().anchor.get().hasTarget();
    }

    public static void reset(BaseFilmController controller)
    {
        CrowdStage stage = controller == null ? null : STAGES.get(controller);

        if (stage != null) stage.timeline.reset();
    }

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

            STAGES.remove(controller);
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
