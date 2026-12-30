package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.ModeLog;
import mchorse.bbs_mod.settings.values.core.ValueString;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What is made of people, any of whom can be taken out to get a replay of their own. */
public interface People
{
    /** One of them, with the number it can be found by again. */
    public record Person(int id, CrowdAgent agent)
    {}

    public List<Person> getPeople(Act<?> act);

    public ModeLog getLog(Act<?> act, int id);

    /** A new body for someone, just like the one it has. */
    public CrowdBody createBody(int id, CrowdAgent agent);

    public float getSizeVariation();

    public float getAnimationSpeed();

    /** The numbers of those who are gone, each with a colon and which one in that place it is. */
    public ValueString getTakenOut();

    public static Set<String> parse(String takenOut)
    {
        return takenOut.isEmpty() ? Set.of() : new HashSet<>(List.of(takenOut.split(",")));
    }

    /** Who it is right now: the next one may be on the way already while the last one is still fading. */
    public static int getGeneration(CrowdAgent agent)
    {
        return agent.generation - (agent.hiddenUntil != 0 ? 1 : 0);
    }

    public static String getKey(int id, int generation)
    {
        return id + ":" + generation;
    }
}
