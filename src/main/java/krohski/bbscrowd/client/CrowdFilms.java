package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.StageForm;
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

/** Lets the crowds, the traffic and the fights of a film know which film they are in, and when it changes. */
public class CrowdFilms
{
    private static final Set<StageRenderer<?, ?>> CROWDS = Collections.newSetFromMap(new WeakHashMap<>());

    private static final Map<BaseFilmController, Stage> STAGES = new WeakHashMap<>();

    /** The crowds that go together with this one, or null when it keeps to itself. */
    public static Stage getStage(StageRenderer<?, ?> crowd)
    {
        BaseFilmController controller = crowd.getController();

        if (!mingles(crowd, controller)) return null;

        List<StageRenderer<?, ?>> crowds = new ArrayList<>();

        /* In the order of the film, so it's the same every time */
        for (Replay replay : controller.film.replays.getList())
        {
            IEntity entity = controller.getEntities().get(replay.getId());

            if (entity != null && entity.getForm() instanceof StageForm && FormUtilsClient.getRenderer(entity.getForm()) instanceof StageRenderer<?, ?> renderer && mingles(renderer, controller))
            {
                crowds.add(renderer);
            }
        }

        if (crowds.size() < 2 || !crowds.contains(crowd)) return null;

        Stage stage = STAGES.get(controller);

        if (stage == null || !stage.members.equals(crowds))
        {
            stage = new Stage(crowds);
            STAGES.put(controller, stage);
        }

        return stage;
    }

    /** The one that draws given replay in the film editor. */
    public static StageRenderer<?, ?> find(BaseFilmController controller, Replay replay)
    {
        for (StageRenderer<?, ?> crowd : CROWDS)
        {
            if (replay != null && crowd.getController() == controller && crowd.getReplay() == replay) return crowd;
        }

        return null;
    }

    private static boolean mingles(StageRenderer<?, ?> crowd, BaseFilmController controller)
    {
        Replay replay = crowd.getReplay();

        /* A looping replay has a time of its own */
        return replay != null
            && crowd.getController() == controller
            && replay.form.get() instanceof StageForm form
            && form.isMingling()
            && replay.looping.get() <= 0
            && replay.enabled.get()
            && !replay.relative.get()
            && crowd.getActor() != null
            && crowd.getActor().getWorld() != null
            && !crowd.getForm().anchor.get().hasTarget();
    }

    public static void reset(BaseFilmController controller)
    {
        Stage stage = controller == null ? null : STAGES.get(controller);

        if (stage != null) stage.timeline.reset();
    }

    public static void setup()
    {
        FilmEvents.CREATED.register(CrowdFilms::bind);
        FilmEvents.TICK_BEFORE.register((controller, ticks) -> bind(controller));
        FilmEvents.SHUTDOWN.register((controller) ->
        {
            for (StageRenderer<?, ?> crowd : CROWDS)
            {
                crowd.unbind(controller);
            }

            STAGES.remove(controller);
        });

        FilmEditEvents.CHANGED.register((film, values, cause) ->
        {
            for (StageRenderer<?, ?> crowd : CROWDS)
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
            if (context.entity != null && context.entity.getForm() instanceof StageForm)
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

            if (entity != null && entity.getForm() instanceof StageForm && FormUtilsClient.getRenderer(entity.getForm()) instanceof StageRenderer<?, ?> renderer)
            {
                CROWDS.add(renderer);
                renderer.bind(controller, replay, entity);
            }
        }
    }
}
