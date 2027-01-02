package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** Everything the simulation is told for one tick. Distances are in blocks, speeds in blocks per second. */
public class CrowdInput extends StageInput
{
    /** Follow the routes, or wander when there are none */
    public static final int WALK = 0;
    /** Wander around the area */
    public static final int WANDER = 1;
    /** Stay in place */
    public static final int STAND = 2;
    /** Wait in a line and move up as the first one is served */
    public static final int QUEUE = 3;
    /** March along the route in rows */
    public static final int PARADE = 4;
    /** Stand along the routes in small groups and chat, while others walk by */
    public static final int HALL = 5;

    public static final int END_TURN = 0;
    public static final int END_RESTART = 1;
    public static final int END_LOOP = 2;
    /** Fade away, and someone else comes in at the other end */
    public static final int END_FADE = 3;

    public static final int BOTH_WAYS = 0;
    public static final int FORWARD = 1;
    public static final int BACKWARD = 2;

    /** People in a hurry find a way past the others */
    public static final int DODGE = 0;
    /** People in a hurry run into the others */
    public static final int BUMP = 1;

    public static final int MINGLE_OFF = 0;
    /** Step around the NPCs of other crowds */
    public static final int MINGLE_DODGE = 1;
    /** And stop to talk with them as well */
    public static final int MINGLE_TALK = 2;

    public int behavior;
    public int mingle;
    public int count;
    public long seed;

    public double walkSpeed = 2D;
    public double runSpeed = 5D;
    public double speedVariation = 0.25D;
    public double spacing = 0.9D;

    public boolean run;
    public boolean panic;
    public boolean gather;

    /** How many are in a hurry, from 0 to 1 */
    public double hurry;
    public int contact;

    public double talkChance = 0.5D;
    public int talkMin = 60;
    public int talkMax = 160;
    public int talkGroup = 3;
    public double stopChance = 0.3D;

    public double pathWidth = 3D;
    public int pathEnds;
    public int direction;
    /** How likely NPCs turn into another route where it crosses theirs */
    public double switchChance;

    /** How often someone goes home and somebody else comes along, from 0 to 1 */
    public double leaveChance;
    /** How long it takes to fade in or out */
    public int fadeTicks = 20;

    /** How often people who watch or wait say or show something, from 0 to 1 */
    public double reactChance;

    public int queueTicks = 80;
    public int columns = 4;
    public double rowGap = 1.4D;

    /** How many walk with a friend, from 0 to 1 */
    public double company;

    /* Hallways */
    public int hallSide;
    /** How many walk through instead of standing around, from 0 to 1 */
    public double walkers = 0.3D;
    public double aloneChance = 0.2D;

    /* The ones it's all about */
    public boolean starLook = true;
    /** Everyone comes and surrounds them, or runs away from them */
    public boolean starFollow;
    public boolean starFlee;
    /** From how far away they are noticed */
    public double starRange = 12D;

    /** How many have an umbrella with them when it rains, from 0 to 1 */
    public double umbrellas = 0.55D;
    /** How many are still around at night, from 0 to 1 */
    public double nightShare = 0.4D;

    /** People come through doors and from around the corner instead of out of thin air; films from before 0.5 don't have that */
    public boolean modern;
    /** How many of them are there at all, from 0 to 1 */
    public double density = 1D;
    public final List<Door> doors = new ArrayList<>();
    /** What those do who are afraid, see {@link Fear} */
    public int surrender;

    /** The crowd's own position, and how far around it NPCs are when no area says otherwise */
    public double x;
    public double y;
    public double z;
    public double radius = 8D;

    public final List<CrowdPath> paths = new ArrayList<>();
    public final List<CrowdArea> areas = new ArrayList<>();
    /** Cars and fighters around, and where to cross the road, see {@link Act#meet} */
    public final List<Obstacle> obstacles = new ArrayList<>();
    public final List<Signal> signals = new ArrayList<>();
    /** Places along the routes to stop at: the route, the distance along it, and the chance */
    public final List<double[]> stops = new ArrayList<>();

    /** Stalls and tables, see {@link Residents} */
    public final List<Place> places = new ArrayList<>();
    /** Everyone raises their mugs */
    public boolean toast;
    /** How much they drink instead of talking, from 0 to 1 */
    public double drink = 0.25D;
}
