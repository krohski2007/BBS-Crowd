package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** Everything the traffic is told for one tick. Distances are in blocks, speeds in blocks per second. */
public class TrafficInput
{
    /**
     * One of the vehicles there are.
     *
     * @param weight how common it is compared to the others
     * @param bike leans into corners, and doesn't keep to the middle of its lane
     */
    public record Kind(double length, double width, int weight, boolean bike)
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

    public double y;

    public final List<Kind> kinds = new ArrayList<>();
    public final List<CrowdPath> paths = new ArrayList<>();
    /** Only the dangerous ones matter here: nobody drives into those */
    public final List<CrowdArea> areas = new ArrayList<>();
    public final List<Obstacle> obstacles = new ArrayList<>();

    /** From the middle of the road to its edge. */
    public double getHalfWidth()
    {
        return this.laneWidth * this.lanes * (this.oneWay ? 0.5D : 1D);
    }
}
