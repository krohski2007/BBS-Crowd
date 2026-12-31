package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** Everything the traffic is told for one tick. Distances are in blocks, speeds in blocks per second. */
public class TrafficInput extends StageInput
{
    /** Nobody gets off a bike, one or two get out of a car, and several out of a bus */
    public static final int NOBODY = 0;
    public static final int SOMEONE = 1;
    public static final int PASSENGERS = 2;

    /**
     * One of the vehicles there are.
     *
     * @param weight how common it is compared to the others
     * @param bike leans into corners, and doesn't keep to the middle of its lane
     * @param carries how many get on and off
     */
    public record Kind(double length, double width, int weight, boolean bike, int carries)
    {
        public Kind(double length, double width, int weight, boolean bike)
        {
            this(length, width, weight, bike, bike ? NOBODY : SOMEONE);
        }
    }

    public static final int CROSSWALK = 0;
    public static final int STOP = 1;
    public static final int CRASH = 2;

    /**
     * Something that happens at one place of a road.
     *
     * @param at how far along the route, and {@code side} how far to the right of it
     * @param active whether it's in use at the moment
     * @param option a light for a crosswalk; whether cars stop at a stop, too
     * @param people how many wait there
     * @param ticks how long they stop for
     */
    public record Spot(int type, int route, double at, double side, double x, double y, double z, boolean active, boolean option, int people, int ticks)
    {}

    public int count = 8;
    public long seed;
    public double speed = 8D;
    public double speedVariation = 0.2D;
    /** What is left between two that stand behind each other */
    public double gap = 1.4D;
    /** Everyone brakes and waits */
    public boolean stop;
    public boolean oneWay;
    /** Which side of the road is the right one */
    public boolean keepLeft;
    public double laneWidth = 3D;
    /** In each direction */
    public int lanes = 1;
    public int fadeTicks = 20;
    /** Stops for people, and is seen by them */
    public boolean mingle;
    /** Lights and stripes wherever two routes cross */
    public boolean lights;
    /** How long it stays green */
    public int greenTicks = 160;
    /** How many are still around at night, from 0 to 1 */
    public double nightShare = 0.5D;

    public double y;

    public final List<Kind> kinds = new ArrayList<>();
    public final List<CrowdPath> paths = new ArrayList<>();
    public final List<Spot> spots = new ArrayList<>();
    /** Only the dangerous ones matter here: nobody drives into those */
    public final List<CrowdArea> areas = new ArrayList<>();
    public final List<Obstacle> obstacles = new ArrayList<>();

    /** From the middle of the road to its edge. */
    public double getHalfWidth()
    {
        return this.laneWidth * this.lanes * (this.oneWay ? 0.5D : 1D);
    }
}
