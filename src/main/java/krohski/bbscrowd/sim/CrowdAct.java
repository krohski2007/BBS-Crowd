package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** A crowd, for a timeline. */
public class CrowdAct implements Act<CrowdInput>
{
    public final CrowdSimulation simulation;

    public final Residents residents = new Residents();

    private final List<ModeLog> logs = new ArrayList<>();
    private final List<ModeLog> residentLogs = new ArrayList<>();
    private Surroundings surroundings = Surroundings.NONE;

    private record State(List<CrowdAgent> agents, List<CrowdAgent> residents, List<Place> places)
    {}

    public CrowdAct(int id)
    {
        this.simulation = new CrowdSimulation(id);
        this.simulation.served = this.residents::isOpen;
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

    public ModeLog getResidentLog(int index)
    {
        return this.residentLogs.get(index);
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
            if (agent.hiddenUntil == 0) out.obstacles.add(toObstacle(agent));
        }

        for (CrowdAgent agent : this.residents.agents)
        {
            if (agent.hiddenUntil == 0) out.obstacles.add(toObstacle(agent));
        }
    }

    private static Obstacle toObstacle(CrowdAgent agent)
    {
        double speed = Math.hypot(agent.velocityX, agent.velocityZ);

        return new Obstacle(agent.x, agent.y, agent.z, speed < 1.0E-4D ? 1D : agent.velocityX / speed, speed < 1.0E-4D ? 0D : agent.velocityZ / speed, 0.3D, 0.3D, speed, false);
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
        this.residents.agents.clear();
        this.residents.step(0, input, ground, this.simulation.agents);
    }

    @Override
    public void step(int tick, CrowdInput input, Ground ground)
    {
        input = this.surroundings.isEmpty() ? input : this.complete(input);

        for (CrowdAgent agent : this.residents.agents)
        {
            if (agent.hiddenUntil == 0 && agent.mode.moving) input.obstacles.add(toObstacle(agent));
        }

        this.simulation.step(tick, input, ground);

        if (!input.places.isEmpty() || !this.residents.agents.isEmpty()) this.residents.step(tick, input, ground, this.simulation.agents);
    }

    @Override
    public void log(int tick)
    {
        log(tick, this.simulation.agents, this.logs);
        log(tick, this.residents.agents, this.residentLogs);
    }

    private static void log(int tick, List<CrowdAgent> agents, List<ModeLog> logs)
    {
        while (logs.size() < agents.size())
        {
            logs.add(new ModeLog());
        }

        for (int i = 0; i < agents.size(); i++)
        {
            CrowdAgent agent = agents.get(i);

            logs.get(i).put(tick, agent.mode, agent.stride, agent.mode == CrowdMode.SURRENDER ? Fear.getTake(agent) : -1);
        }
    }

    @Override
    public void clear()
    {
        this.simulation.agents.clear();
        this.logs.clear();
        this.residents.agents.clear();
        this.residents.places.clear();
        this.residentLogs.clear();
        this.surroundings = Surroundings.NONE;
    }

    @Override
    public Object save()
    {
        return new State(copy(this.simulation.agents), copy(this.residents.agents), List.copyOf(this.residents.places));
    }

    @Override
    public void restore(Object state)
    {
        State last = (State) state;

        this.simulation.agents = copy(last.agents());
        this.residents.agents = copy(last.residents());
        this.residents.places.clear();
        this.residents.places.addAll(last.places());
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
