package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.ModeLog;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;

import java.util.ArrayList;
import java.util.List;

/** Turns someone out of a crowd or a fight into a replay of its own, with keyframes for all that it does. */
public class NpcExtractor
{
    /** How far off the keyframes may be, in blocks and in degrees. The more, the fewer there are to work with */
    private static final double PLACE = 0.07D;
    private static final double TURN = 6D;
    private static final int LIMIT = 20 * 60 * 20;

    private final StageRenderer<?, ?> renderer;
    private final People people;
    private final int id;
    private final int generation;

    /** Everything about it, tick after tick */
    private final List<double[]> places = new ArrayList<>();
    private final List<double[]> turns = new ArrayList<>();
    private int from;

    private NpcExtractor(StageRenderer<?, ?> renderer, People people, int id, int generation)
    {
        this.renderer = renderer;
        this.people = people;
        this.id = id;
        this.generation = generation;
    }

    /** @return the new replay, or null when that one isn't around */
    public static Replay extract(StageRenderer<?, ?> renderer, int id, int generation)
    {
        return renderer instanceof People people ? new NpcExtractor(renderer, people, id, generation).extract() : null;
    }

    private static CrowdAgent find(People people, Act<?> act, int id)
    {
        for (People.Person person : people.getPeople(act))
        {
            if (person.id() == id) return person.agent();
        }

        return null;
    }

    private Replay extract()
    {
        Film film = this.renderer.getController().film;
        int now = this.renderer.getFilmTick();
        int length = Math.min(LIMIT, Math.max(film.calculateDuration(), now + 20));
        CrowdBody body = null;
        Act<?> act = null;

        for (int tick = 0; tick <= length; tick++)
        {
            act = this.renderer.getAct(tick);

            CrowdAgent agent = find(this.people, act, this.id);

            if (agent == null || agent.generation != this.generation || agent.hiddenUntil != 0)
            {
                if (this.places.isEmpty()) continue;

                break;
            }

            if (this.places.isEmpty())
            {
                this.from = tick;
                body = this.people.createBody(this.id, agent);
            }

            this.places.add(new double[] {agent.x, agent.y, agent.z});
            this.turns.add(new double[] {unwrap(agent.yaw, 0), unwrap(agent.headYaw, 1), agent.headPitch});
        }

        if (body == null) return null;

        /* Put together on its own, so that the film changes only once */
        Replay replay = new Replay("");
        List<ActionsConfig> actions = new ArrayList<>();
        List<Integer> times = new ArrayList<>();

        this.readActions(this.people.getLog(act, this.id), body, actions, times);

        Form form = body.form;
        float scale = body.getScale(this.people.getSizeVariation());

        form.transform.get().scale.mul(scale);

        if (!actions.isEmpty() && form instanceof ModelForm model) model.actions.set(actions.get(0));

        if (form instanceof ModelForm model) model.model.set(CrowdModels.toFull(model.model.get()));

        replay.form.set(form);
        replay.label.set("NPC " + (this.id % 1000 + 1));
        replay.shadowSize.set(0.45F * scale);
        this.insertKeyframes(replay);

        for (int i = 0; i < actions.size(); i++)
        {
            insert(replay, "actions", times.get(i), actions.get(i));
        }

        int until = this.from + this.places.size();

        if (this.from > 0) insert(replay, FormUtils.getPropertyPath(form.visible), 0, false);
        if (this.from > 0 || until <= length) insert(replay, FormUtils.getPropertyPath(form.visible), this.from, true);
        if (until <= length) insert(replay, FormUtils.getPropertyPath(form.visible), until, false);

        Replay original = this.renderer.getReplay();
        Replay[] added = new Replay[1];

        BaseValue.edit(film, (value) ->
        {
            ValueString takenOut = getTakenOut(original.form.get());
            String key = People.getKey(this.id, this.generation);

            added[0] = film.replays.addReplay();
            added[0].copy(replay);
            added[0].category.set(original.category.get());

            if (takenOut != null) takenOut.set(takenOut.get().isEmpty() ? key : takenOut.get() + "," + key);

            ValueString extras = getExtras(original.form.get());

            if (extras != null) extras.set(extras.get().isEmpty() ? added[0].getId() : extras.get() + "," + added[0].getId());
        });

        return added[0];
    }

    private static ValueString getTakenOut(Form form)
    {
        return form instanceof CrowdForm crowd ? crowd.takenOut : form instanceof FightForm fight ? fight.takenOut : form instanceof ChaseForm chase ? chase.takenOut : null;
    }

    private static ValueString getExtras(Form form)
    {
        return form instanceof CrowdForm crowd ? crowd.extras : form instanceof FightForm fight ? fight.extras : form instanceof ChaseForm chase ? chase.extras : null;
    }

    /** Angles that don't jump from 180 to -180. */
    private double unwrap(double angle, int index)
    {
        if (this.turns.isEmpty()) return angle;

        double last = this.turns.get(this.turns.size() - 1)[index];

        return last + Math.IEEEremainder(angle - last, 360D);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void insert(Replay replay, String property, int tick, Object value)
    {
        ((KeyframeChannel) replay.properties.getOrCreate(replay.form.get(), property)).insert(tick, value);
    }

    private void insertKeyframes(Replay replay)
    {
        for (int i : simplify(this.places, PLACE))
        {
            double[] place = this.places.get(i);

            replay.keyframes.x.insert(this.from + i, place[0]);
            replay.keyframes.y.insert(this.from + i, place[1]);
            replay.keyframes.z.insert(this.from + i, place[2]);
        }

        for (int i : simplify(this.turns, TURN))
        {
            double[] turn = this.turns.get(i);

            replay.keyframes.bodyYaw.insert(this.from + i, turn[0]);
            replay.keyframes.yaw.insert(this.from + i, turn[1]);
            replay.keyframes.headYaw.insert(this.from + i, turn[1]);
            replay.keyframes.pitch.insert(this.from + i, turn[2]);
        }

        replay.keyframes.grounded.insert(0F, 1D);
    }

    /** One for each thing it does, but not for every little change of its pace. */
    private void readActions(ModeLog log, CrowdBody body, List<ActionsConfig> actions, List<Integer> times)
    {
        int until = this.from + this.places.size();
        CrowdMode last = null;
        float stride = 0F;

        for (int i = log.find(this.from); i < log.getSize() && log.getTick(i) < until; i++)
        {
            CrowdMode mode = log.getMode(i);
            boolean paced = mode.moving && Math.abs(log.getStride(i) - stride) > Math.max(0.02F, stride * 0.2F);

            if (mode == last && !paced) continue;

            ActionsConfig config = body.createActions(log, i, this.people.getAnimationSpeed());

            if (config == null) return;

            last = mode;
            stride = log.getStride(i);
            actions.add(config);
            times.add(Math.max(this.from, log.getTick(i)));
        }
    }

    /** Which of the points are enough to draw nearly the same line. */
    private static List<Integer> simplify(List<double[]> points, double tolerance)
    {
        boolean[] keep = new boolean[points.size()];
        List<int[]> open = new ArrayList<>();
        List<Integer> result = new ArrayList<>();

        keep[0] = keep[points.size() - 1] = true;
        open.add(new int[] {0, points.size() - 1});

        while (!open.isEmpty())
        {
            int[] range = open.remove(open.size() - 1);
            double[] a = points.get(range[0]);
            double[] b = points.get(range[1]);
            double worst = tolerance;
            int at = -1;

            for (int i = range[0] + 1; i < range[1]; i++)
            {
                double f = (i - range[0]) / (double) (range[1] - range[0]);
                double[] point = points.get(i);
                double off = 0D;

                for (int j = 0; j < point.length; j++) off = Math.max(off, Math.abs(a[j] + (b[j] - a[j]) * f - point[j]));

                if (off > worst)
                {
                    worst = off;
                    at = i;
                }
            }

            if (at < 0) continue;

            keep[at] = true;
            open.add(new int[] {range[0], at});
            open.add(new int[] {at, range[1]});
        }

        for (int i = 0; i < keep.length; i++)
        {
            if (keep[i]) result.add(i);
        }

        return result;
    }
}
