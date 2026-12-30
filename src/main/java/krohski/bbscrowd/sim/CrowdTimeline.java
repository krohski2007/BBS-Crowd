package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The simulation laid out in time: asks it for any tick, and it gets there. Going back restarts
 * from the closest kept state, so scrubbing and playing show the same thing.
 *
 * <p>Usually there is one crowd in it. Crowds that mind each other share a timeline, as none of
 * them can get to a tick without the others.</p>
 */
public class CrowdTimeline
{
    private static final int INTERVAL = 40;

    /** What a crowd is told at any tick, and what it walks on */
    public record Member(IntFunction<CrowdInput> inputs, Ground ground)
    {}

    private final List<CrowdSimulation> crowds = new ArrayList<>();
    private final List<List<List<CrowdAgent>>> checkpoints = new ArrayList<>();
    private final List<List<ModeLog>> logs = new ArrayList<>();

    private int tick = -1;

    public CrowdTimeline()
    {
        this(1);
    }

    public CrowdTimeline(int size)
    {
        for (int i = 0; i < size; i++)
        {
            this.crowds.add(new CrowdSimulation(i));
            this.logs.add(new ArrayList<>());
        }

        for (CrowdSimulation crowd : this.crowds)
        {
            crowd.setCrowds(this.crowds);
        }
    }

    public int getTick()
    {
        return this.tick;
    }

    public List<CrowdAgent> getAgents()
    {
        return this.getAgents(0);
    }

    public List<CrowdAgent> getAgents(int crowd)
    {
        return this.crowds.get(crowd).agents;
    }

    public ModeLog getLog(int crowd, int index)
    {
        return this.logs.get(crowd).get(index);
    }

    /** Forget everything: something it was calculated from has changed. */
    public void reset()
    {
        this.tick = -1;
        this.checkpoints.clear();

        for (int i = 0; i < this.crowds.size(); i++)
        {
            this.crowds.get(i).agents.clear();
            this.logs.get(i).clear();
        }
    }

    public void seek(int target, IntFunction<CrowdInput> inputs, Ground ground)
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
            this.start(members);
            this.record();
        }
        else if (target < this.tick)
        {
            this.restore(target / INTERVAL);
        }
        else if (target / INTERVAL < this.checkpoints.size() && target / INTERVAL * INTERVAL > this.tick)
        {
            this.restore(target / INTERVAL);
        }

        while (this.tick < target)
        {
            this.tick += 1;

            List<CrowdInput> inputs = this.read(members, this.tick);

            for (int i = 0; i < this.crowds.size(); i++)
            {
                this.crowds.get(i).step(this.tick, inputs.get(i), members.get(i).ground());
            }

            this.record();
        }
    }

    private void start(List<Member> members)
    {
        List<CrowdInput> inputs = this.read(members, 0);

        for (int i = 0; i < this.crowds.size(); i++)
        {
            this.crowds.get(i).start(inputs.get(i), members.get(i).ground());
        }

        this.tick = 0;
    }

    private List<CrowdInput> read(List<Member> members, int tick)
    {
        List<CrowdInput> inputs = new ArrayList<>();

        for (int i = 0; i < this.crowds.size(); i++)
        {
            CrowdInput input = members.get(i).inputs().apply(tick);

            inputs.add(input);
            this.crowds.get(i).tell(input);
        }

        return inputs;
    }

    /** One tick further, without a way back: for previews that just keep running. */
    public void advance(CrowdInput input, Ground ground)
    {
        CrowdSimulation crowd = this.crowds.get(0);

        if (this.tick < 0)
        {
            crowd.start(input, ground);
            this.tick = 0;
        }
        else
        {
            this.tick += 1;
            crowd.step(this.tick, input, ground);
        }

        this.log();
    }

    private void record()
    {
        if (this.tick % INTERVAL == 0 && this.tick / INTERVAL == this.checkpoints.size())
        {
            List<List<CrowdAgent>> state = new ArrayList<>();

            for (CrowdSimulation crowd : this.crowds)
            {
                state.add(copy(crowd.agents));
            }

            this.checkpoints.add(state);
        }

        this.log();
    }

    private void log()
    {
        for (int i = 0; i < this.crowds.size(); i++)
        {
            List<CrowdAgent> agents = this.crowds.get(i).agents;
            List<ModeLog> logs = this.logs.get(i);

            while (logs.size() < agents.size())
            {
                logs.add(new ModeLog());
            }

            for (int j = 0; j < agents.size(); j++)
            {
                CrowdAgent agent = agents.get(j);

                logs.get(j).put(this.tick, agent.mode, agent.stride);
            }
        }
    }

    private void restore(int index)
    {
        List<List<CrowdAgent>> state = this.checkpoints.get(index);

        for (int i = 0; i < this.crowds.size(); i++)
        {
            this.crowds.get(i).agents = copy(state.get(i));
        }

        this.tick = index * INTERVAL;
    }

    private static List<CrowdAgent> copy(List<CrowdAgent> agents)
    {
        List<CrowdAgent> list = new ArrayList<>(agents.size());

        for (CrowdAgent agent : agents)
        {
            list.add(agent.copy());
        }

        return list;
    }
}
