package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** Everything the simulation is told for one tick. Distances are in blocks, speeds in blocks per second. */
public class CrowdInput
{
    /** Follow the routes, or wander when there are none */
    public static final int WALK = 0;
    /** Wander around the area */
    public static final int WANDER = 1;
    /** Stay in place */
    public static final int STAND = 2;

    public static final int END_TURN = 0;
    public static final int END_RESTART = 1;
    public static final int END_LOOP = 2;

    public int behavior;
    public int count;
    public long seed;

    public double walkSpeed = 2D;
    public double runSpeed = 5D;
    public double speedVariation = 0.25D;
    public double spacing = 0.9D;

    public boolean run;
    public boolean panic;
    public boolean gather;

    public double talkChance = 0.5D;
    public int talkMin = 60;
    public int talkMax = 160;
    public int talkGroup = 3;
    public double stopChance = 0.3D;

    public double pathWidth = 3D;
    public int pathEnds;
    public boolean twoWay = true;

    /** The crowd's own position, and how far around it NPCs are when no area says otherwise */
    public double x;
    public double y;
    public double z;
    public double radius = 8D;

    public final List<CrowdPath> paths = new ArrayList<>();
    public final List<CrowdArea> areas = new ArrayList<>();
}
