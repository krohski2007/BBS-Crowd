package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * A simulation laid out in time: asks it for any tick, and it gets there. Going back restarts from
 * the closest kept state, so scrubbing and playing show the same thing.
 *
 * <p>Usually there is one act in it. Those that mind each other share a timeline, as none of them
 * can get to a tick without the others.</p>
 */
public class Timeline
{
    private static final int INTERVAL = 40;

    /** What an act is told at any tick, and what it stands on */
    public record Member(IntFunction<?> inputs, Ground ground)
    {}

    protected final List<Act<Object>> acts = new ArrayList<>();
    private final List<Object[]> checkpoints = new ArrayList<>();

    private int tick = -1;

    public Timeline(List<? extends Act<?>> acts)
    {
        for (Act<?> act : acts)
        {
            this.acts.add(cast(act));
        }
    }

    /** Whoever puts the acts together sees to it that they get the inputs they know. */
    @SuppressWarnings("unchecked")
    private static Act<Object> cast(Act<?> act)
    {
        return (Act<Object>) act;
    }

    public int getTick()
    {
        return this.tick;
    }

    /** Forget everything: something it was calculated from has changed. */
    public void reset()
    {
        this.tick = -1;
        this.checkpoints.clear();

        for (Act<Object> act : this.acts)
        {
            act.clear();
        }
    }

    public void seek(int target, IntFunction<?> inputs, Ground ground)
    {
        this.seek(target, List.of(new Member(inputs, ground)));
    }

    public void seek(int target, List<Member> members)
    {
        target = Math.max(0, target);

        if (target == this.tick)
        {
            return;
        }

        if (this.tick < 0)
        {
            this.reset();

            List<Object> inputs = this.read(members, 0);

            for (int i = 0; i < this.acts.size(); i++)
            {
                this.acts.get(i).start(inputs.get(i), members.get(i).ground());
            }

            this.tick = 0;
            this.record();
        }
        else if (target < this.tick || target / INTERVAL < this.checkpoints.size() && target / INTERVAL * INTERVAL > this.tick)
        {
            this.restore(target / INTERVAL);
        }

        while (this.tick < target)
        {
            this.tick += 1;

            List<Object> inputs = this.read(members, this.tick);

            this.introduce();

            for (int i = 0; i < this.acts.size(); i++)
            {
                this.acts.get(i).step(this.tick, inputs.get(i), members.get(i).ground());
            }

            this.record();
        }
    }

    private List<Object> read(List<Member> members, int tick)
    {
        List<Object> inputs = new ArrayList<>();

        for (int i = 0; i < this.acts.size(); i++)
        {
            Object input = members.get(i).inputs().apply(tick);

            inputs.add(input);
            this.acts.get(i).tell(input);
        }

        return inputs;
    }

    /** Everyone gets to know what the others were up to before anyone moves, so the order doesn't matter. */
    private void introduce()
    {
        if (this.acts.size() < 2) return;

        List<List<Obstacle>> obstacles = new ArrayList<>();
        List<List<CrowdArea>> areas = new ArrayList<>();

        for (Act<Object> act : this.acts)
        {
            List<Obstacle> taken = new ArrayList<>();
            List<CrowdArea> noticed = new ArrayList<>();

            act.addObstacles(taken);
            act.addAreas(noticed);
            obstacles.add(taken);
            areas.add(noticed);
        }

        for (int i = 0; i < this.acts.size(); i++)
        {
            List<Obstacle> taken = new ArrayList<>();
            List<CrowdArea> noticed = new ArrayList<>();

            for (int j = 0; j < this.acts.size(); j++)
            {
                /* Crowds know each other better than that */
                if (i == j || isCrowd(this.acts.get(i)) && isCrowd(this.acts.get(j))) continue;

                taken.addAll(obstacles.get(j));
                noticed.addAll(areas.get(j));
            }

            this.acts.get(i).meet(taken, noticed);
        }
    }

    private static boolean isCrowd(Object act)
    {
        return act instanceof CrowdAct;
    }

    /** One tick further, without a way back: for previews that just keep running. */
    public void advance(Object input, Ground ground)
    {
        Act<Object> act = this.acts.get(0);

        this.tick += 1;

        if (this.tick == 0) act.start(input, ground);
        else act.step(this.tick, input, ground);

        act.log(this.tick);
    }

    private void record()
    {
        if (this.tick % INTERVAL == 0 && this.tick / INTERVAL == this.checkpoints.size())
        {
            Object[] state = new Object[this.acts.size()];

            for (int i = 0; i < state.length; i++)
            {
                state[i] = this.acts.get(i).save();
            }

            this.checkpoints.add(state);
        }

        for (Act<Object> act : this.acts)
        {
            act.log(this.tick);
        }
    }

    private void restore(int index)
    {
        Object[] state = this.checkpoints.get(index);

        for (int i = 0; i < state.length; i++)
        {
            this.acts.get(i).restore(state[i]);
        }

        this.tick = index * INTERVAL;
    }
}
