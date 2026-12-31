package krohski.bbscrowd.sim;

/** When which light is on. It only depends on the time, so there is nothing to remember about it. */
public final class Lights
{
    public static final int GREEN = 0;
    public static final int YELLOW = 1;
    public static final int RED = 2;

    private static final int WARNING = 40;
    /** Everyone has red for a moment, for the last ones to get off */
    private static final int CLEAR = 30;
    /** What people need to get to the other side, before the cars get their green back */
    private static final int CROSSING = 75;
    private static final int WALK = 100;

    private Lights()
    {}

    /** @param first which one of the two roads of a crossing it is */
    public static int get(int tick, int green, boolean first)
    {
        int half = green + WARNING + CLEAR;
        int at = Math.floorMod(first ? tick : tick + half, half * 2);

        return at < green ? GREEN : at < green + WARNING ? YELLOW : RED;
    }

    /** Whether people may cross the road that has this light. */
    public static boolean mayWalk(int tick, int green, boolean first)
    {
        int half = green + WARNING + CLEAR;
        int at = Math.floorMod(first ? tick : tick + half, half * 2);

        return at >= green + WARNING + CLEAR / 2 && at < half * 2 - Math.min(CROSSING, green / 2);
    }

    /** Somewhere along a road, where nothing but people cross. */
    public static int getSingle(int tick, int green)
    {
        int at = Math.floorMod(tick, green + WARNING + CLEAR + WALK + CROSSING);

        return at < green ? GREEN : at < green + WARNING ? YELLOW : RED;
    }

    public static boolean mayWalkSingle(int tick, int green)
    {
        int at = Math.floorMod(tick, green + WARNING + CLEAR + WALK + CROSSING);

        return at >= green + WARNING + CLEAR / 2 && at < green + WARNING + CLEAR + WALK;
    }
}
