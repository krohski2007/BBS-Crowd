package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** A crowd, for a timeline. */
public class CrowdAct implements Act<CrowdInput>
{
    public final CrowdSimulation simulation;

    private final List<ModeLog> logs = new ArrayList<>();
    private Surroundings surroundings = Surroundings.NONE;

    public CrowdAct(int id)
    {
        this.simulation = new CrowdSimulation(id);
    }

    /** Crowds that mind each other, numbered in this order. */
    public static List<CrowdAct> create(int size)
    {
        List<CrowdAct> acts = new ArrayList<>();
        List<CrowdSimulation> crowds = new ArrayList<>();

        for (int i = 0; i < size; i++)
        {
            CrowdAct act = new CrowdAct(i);

            acts.add(act);
            crowds.add(act.simulation);
        }

        for (CrowdSimulation crowd : crowds)
        {
            crowd.setCrowds(crowds);
        }

        return acts;
    }

    public List<CrowdAgent> getAgents()
    {
        return this.simulation.agents;
    }

    public ModeLog getLog(int index)
    {
        return this.logs.get(index);
    }

    @Override
    public void tell(CrowdInput input)
    {
        this.simulation.tell(input);
    }

    @Override
    public void introduce(Surroundings out)
    {
        for (CrowdAgent agent : this.simulation.agents)
        {
            if (agent.hiddenUntil != 0) continue;

            double speed = Math.hypot(agent.velocityX, agent.velocityZ);

            out.obstacles.add(new Obstacle(agent.x, agent.y, agent.z, speed < 1.0E-4D ? 1D : agent.velocityX / speed, speed < 1.0E-4D ? 0D : agent.velocityZ / speed, 0.3D, 0.3D, speed, false));
        }
    }

    @Override
    public void meet(Surroundings surroundings)
    {
        this.surroundings = surroundings;
    }

    private CrowdInput complete(CrowdInput input)
    {
        input.obstacles.addAll(this.surroundings.obstacles);
        input.areas.addAll(this.surroundings.areas);
        input.signals.addAll(this.surroundings.signals);

        return input;
    }

    @Override
    public void start(CrowdInput input, Ground ground)
    {
        this.simulation.start(input, ground);
    }

    @Override
    public void step(int tick, CrowdInput input, Ground ground)
    {
        this.simulation.step(tick, this.surroundings.isEmpty() ? input : this.complete(input), ground);
    }

    @Override
    public void log(int tick)
    {
        List<CrowdAgent> agents = this.simulation.agents;

        while (this.logs.size() < agents.size())
        {
            this.logs.add(new ModeLog());
        }

        for (int i = 0; i < agents.size(); i++)
        {
            CrowdAgent agent = agents.get(i);

            this.logs.get(i).put(tick, agent.mode, agent.stride, agent.mode == CrowdMode.SURRENDER ? Fear.getTake(agent) : -1);
        }
    }

    @Override
    public void clear()
    {
        this.simulation.agents.clear();
        this.logs.clear();
        this.surroundings = Surroundings.NONE;
    }

    @Override
    public Object save()
    {
        return copy(this.simulation.agents);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void restore(Object state)
    {
        this.simulation.agents = copy((List<CrowdAgent>) state);
    }

    @SuppressWarnings("unchecked")
    static <T extends CrowdAgent> List<T> copy(List<T> agents)
    {
        List<T> list = new ArrayList<>(agents.size());

        for (T agent : agents)
        {
            list.add((T) agent.copy());
        }

        return list;
    }
}
