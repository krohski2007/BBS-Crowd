package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The simulation laid out in time: asks it for any tick, and it gets there. Going back restarts
 * from the closest kept state, so scrubbing and playing show the same thing.
 */
public class CrowdTimeline
{
    private static final int INTERVAL = 40;

    private final CrowdSimulation simulation = new CrowdSimulation();
    private final List<List<CrowdAgent>> checkpoints = new ArrayList<>();
    private final List<ModeLog> logs = new ArrayList<>();

    private int tick = -1;

    public int getTick()
    {
        return this.tick;
    }

    public List<CrowdAgent> getAgents()
    {
        return this.simulation.agents;
    }

    public ModeLog getLog(int index)
    {
        return this.logs.get(index);
    }

    /** Forget everything: something it was calculated from has changed. */
    public void reset()
    {
        this.tick = -1;
        this.checkpoints.clear();
        this.logs.clear();
        this.simulation.agents.clear();
    }

    public void seek(int target, IntFunction<CrowdInput> inputs, Ground ground)
    {
        target = Math.max(0, target);

        if (target == this.tick)
        {
            return;
        }

        if (this.tick < 0)
        {
            this.simulation.start(inputs.apply(0), ground);
            this.checkpoints.clear();
            this.logs.clear();
            this.tick = 0;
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
            this.simulation.step(this.tick, inputs.apply(this.tick), ground);
            this.record();
        }
    }

    /** One tick further, without a way back: for previews that just keep running. */
    public void advance(CrowdInput input, Ground ground)
    {
        if (this.tick < 0)
        {
            this.simulation.start(input, ground);
            this.tick = 0;
        }
        else
        {
            this.tick += 1;
            this.simulation.step(this.tick, input, ground);
        }

        this.log();
    }

    private void record()
    {
        if (this.tick % INTERVAL == 0 && this.tick / INTERVAL == this.checkpoints.size())
        {
            this.checkpoints.add(copy(this.simulation.agents));
        }

        this.log();
    }

    private void log()
    {
        List<CrowdAgent> agents = this.simulation.agents;

        while (this.logs.size() < agents.size())
        {
            this.logs.add(new ModeLog());
        }

        for (int i = 0; i < agents.size(); i++)
        {
            CrowdAgent agent = agents.get(i);

            this.logs.get(i).put(this.tick, agent.mode, agent.stride);
        }
    }

    private void restore(int index)
    {
        this.simulation.agents = copy(this.checkpoints.get(index));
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
