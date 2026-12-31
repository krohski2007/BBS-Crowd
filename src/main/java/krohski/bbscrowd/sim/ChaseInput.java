package krohski.bbscrowd.sim;

/** Everything a chase is told for one tick. Distances are in blocks, speeds in blocks per second. */
public class ChaseInput extends StageInput
{
    /** They get away: out at one end of the route, and in again at the other one */
    public static final int ESCAPE = 0;
    /** That's it, at the end of the route */
    public static final int CAUGHT = 1;

    /** The way they go: a route, or the one a replay takes */
    public CrowdPath path;
    /** How far along that replay is; NaN when there is none */
    public double trail = Double.NaN;

    public long seed;
    public boolean running = true;
    public boolean caught;
    public int ending;
    public double speed = 5D;
    /** How far the first ones are behind */
    public double gap = 5D;

    /** Who runs away: this many people, or somebody in a car */
    public int runners = 1;
    public boolean drives;
    public double runnerLength = 4.25D;
    public double runnerWidth = 1.95D;

    public int cops = 4;
    public int cars = 2;
    public double carLength = 4.25D;
    public double carWidth = 1.95D;

    /** How the cars stand when it's over: from 0, which is in line, to 1, which is all over the place */
    public double scatter;

    public int fadeTicks = 20;
    public boolean mingle;

    public boolean hasTrail()
    {
        return !Double.isNaN(this.trail);
    }
}
