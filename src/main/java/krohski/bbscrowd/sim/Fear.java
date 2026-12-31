package krohski.bbscrowd.sim;

import java.util.List;

/**
 * What someone does who is afraid of somebody: stops dead, and then gives up, backs off, runs, or
 * acts as if nothing had happened. It isn't panic, which is for fires and explosions.
 */
public final class Fear
{
    /** Everyone does something else */
    public static final int RANDOM = 0;
    /** Everyone gives up */
    public static final int ALL = 1;

    /* How it goes */
    public static final int NONE = 0;
    /** Hasn't seen it yet */
    public static final int UNAWARE = 1;
    public static final int STARTLED = 2;
    /* And then one of these */
    public static final int HANDS_UP = 3;
    public static final int KNEEL = 4;
    public static final int SIT = 5;
    public static final int BACK_OFF = 6;
    public static final int FLEE = 7;
    public static final int PRETEND = 8;

    public static final int STARTLE = 14;

    private Fear()
    {}

    public static boolean isGivingUp(int state)
    {
        return state == HANDS_UP || state == KNEEL || state == SIT;
    }

    /** Which of the animations for giving up goes with that. */
    public static int getTake(CrowdAgent agent)
    {
        return switch (agent.fear)
        {
            case KNEEL -> 1 + (agent.getTrait(33) < 0.5D ? 0 : 1);
            case SIT -> 3;
            default -> 0;
        };
    }

    private static int pick(CrowdAgent agent, int surrender)
    {
        double trait = agent.getTrait(31);

        if (surrender == ALL) return trait < 0.4D ? HANDS_UP : trait < 0.82D ? KNEEL : SIT;

        return trait < 0.2D ? HANDS_UP : trait < 0.34D ? KNEEL : trait < 0.4D ? SIT : trait < 0.62D ? BACK_OFF : trait < 0.86D ? FLEE : PRETEND;
    }

    /** The one it's in, or null. */
    public static CrowdArea find(List<CrowdArea> areas, double x, double y, double z)
    {
        for (CrowdArea area : areas)
        {
            if (area.type == CrowdArea.FEAR && Math.abs(area.y - y) < 6D && area.contains(x, z, 0D)) return area;
        }

        return null;
    }

    /** Get someone's fear to this tick. */
    public static void update(CrowdAgent agent, int tick, CrowdArea area, int surrender)
    {
        if (area != null)
        {
            agent.fearX = area.x;
            agent.fearZ = area.z;
            /* It takes a while until they dare to move again, and longest when all of them have given up */
            agent.fearUntil = tick + (surrender == ALL ? 70 : 30) + (int) (agent.getTrait(32) * 60D);

            if (agent.fear == NONE)
            {
                double distance = Math.hypot(agent.x - area.x, agent.z - area.z);

                /* Those close by notice first, and some are too busy */
                agent.fear = UNAWARE;
                agent.fearSince = tick + (int) (distance * 1.4D + agent.getTrait(34) * 8D) + (agent.getTrait(35) > 0.86D ? 34 : 0);
            }
        }

        if (agent.fear == NONE) return;

        if (tick >= agent.fearUntil)
        {
            agent.fear = NONE;
            agent.fearSince = tick;

            return;
        }

        if (agent.fear == UNAWARE)
        {
            if (area == null) agent.fear = NONE;
            else if (tick >= agent.fearSince)
            {
                agent.fear = STARTLED;
                agent.fearSince = tick;
            }
        }
        else if (agent.fear != STARTLED || tick >= agent.fearSince + STARTLE)
        {
            int kind = pick(agent, surrender);

            if (kind != agent.fear)
            {
                agent.fear = kind;
                agent.fearSince = tick;
            }
        }
    }
}
