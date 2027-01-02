package krohski.bbscrowd.sim;

/** Somewhere people sit, drink or sell things, with those who belong to it. */
public class Place
{
    public static final int STALL = 0;
    public static final int TABLE = 1;
    public static final int BARREL = 2;
    public static final int BAR = 3;
    public static final int CAMPFIRE = 4;
    public static final int MUSICIAN = 5;

    /** What a stall has: 0 is up to the addon */
    public static final int GOODS = 7;

    /** The most one of them has */
    public static final int SEATS = 8;

    /** What someone is there for */
    public enum Role
    {
        SITTER, DRINKER, SELLER, KEEPER, MUSICIAN, WAITER;

        public boolean isSelling()
        {
            return this == SELLER || this == KEEPER;
        }
    }

    /** In the frame of the place, whose front is at -Z. The exit is where they get to when they have to leave in a hurry. */
    public record Seat(double x, double z, double faceX, double faceZ, double exitX, double exitZ, Role role)
    {}

    private static final Seat[][] ALL = {
        {new Seat(0D, 0.8D, 0D, -1D, 1.95D, 0.85D, Role.SELLER)},
        {table(-0.84D, -1), table(0.84D, 1), table(0D, -1), table(0D, 1), table(0.84D, -1), table(-0.84D, 1)},
        {around(0.5D, 0.94D), around(2.6D, 0.94D), around(4.7D, 0.94D)},
        {new Seat(0.2D, 0.72D, 0D, -1D, 2.1D, 0.75D, Role.KEEPER), new Seat(-1.25D, -0.82D, 0.25D, 1D, -1.3D, -1.6D, Role.DRINKER), new Seat(1.3D, -0.82D, -0.25D, 1D, 1.3D, -1.6D, Role.DRINKER), waiter(2.1D, 0.1D), waiter(-2.1D, 0.1D), waiter(2.1D, -0.75D)},
        {log(0, -1), log(2, 1), log(1, -1), log(3, 1), log(0, 1), log(2, -1), log(1, 1), log(3, -1)},
        {new Seat(0D, 0D, 0D, -1D, 0D, 0.8D, Role.MUSICIAN)}
    };

    /** Where customers stand */
    private static final double[][] STALL_FRONT = {{0D, -1.02D}, {-0.85D, -1.02D}, {0.85D, -1.02D}};
    private static final double[][] BAR_FRONT = {{0.3D, -0.95D}, {-0.45D, -0.95D}};

    public final int type;
    public final int goods;
    public final double x;
    public final double z;
    /** Snapped to the floor by whoever gets to know it */
    public double y;
    /** How many of the seats are taken, from 0 to 1 */
    public final double people;
    /** How many wait on people, for a bar */
    public int waiters;
    /** The directions of its own X and Z */
    private final double rightX, rightZ, backX, backZ;

    public Place(int type, int goods, double people, double x, double y, double z, double cos, double sin)
    {
        this.type = type;
        this.goods = goods;
        this.people = people;
        this.x = x;
        this.y = y;
        this.z = z;
        this.rightX = cos;
        this.rightZ = sin;
        this.backX = -sin;
        this.backZ = cos;
    }

    private static Seat table(double x, int side)
    {
        return new Seat(x, 0.84D * side, 0D, -side, x, 1.55D * side, Role.SITTER);
    }

    /** At the end of the counter, where they get what was ordered. */
    private static Seat waiter(double x, double z)
    {
        return new Seat(x, z, -Math.signum(x), 0D, x * 1.15D, z - 0.6D, Role.WAITER);
    }

    private static Seat around(double angle, double radius)
    {
        double x = Math.cos(angle);
        double z = Math.sin(angle);

        return new Seat(x * radius, z * radius, -x, -z, x * 1.7D, z * 1.7D, Role.DRINKER);
    }

    private static Seat log(int index, int side)
    {
        double angle = Math.PI / 4D + index * Math.PI / 2D;
        double x = Math.sin(angle);
        double z = Math.cos(angle);

        return new Seat(x * 1.5D + z * 0.46D * side, z * 1.5D - x * 0.46D * side, -x, -z, x * 2.2D, z * 2.2D, Role.SITTER);
    }

    public Seat[] getSeats()
    {
        return ALL[this.type];
    }

    public double[][] getFront()
    {
        return this.type == STALL ? STALL_FRONT : this.type == BAR ? BAR_FRONT : new double[0][];
    }

    /** Where to stand for somebody who brings something, or null when nobody orders here. */
    public double[][] getService()
    {
        return switch (this.type)
        {
            case TABLE -> new double[][] {{1.66D, 0D}, {-1.66D, 0D}};
            case BARREL -> new double[][] {{0.03D, 1.42D}, {-1.24D, -0.7D}, {1.2D, -0.76D}};
            case CAMPFIRE -> new double[][] {{0D, 2.12D}, {2.12D, 0D}, {0D, -2.12D}, {-2.12D, 0D}};
            default -> null;
        };
    }

    public double globalX(double x, double z)
    {
        return this.x + this.rightX * x + this.backX * z;
    }

    public double globalZ(double x, double z)
    {
        return this.z + this.rightZ * x + this.backZ * z;
    }

    /** As entities have it, in degrees. */
    public double getYaw(double x, double z)
    {
        double dx = this.rightX * x + this.backX * z;
        double dz = this.rightZ * x + this.backZ * z;

        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** What others have to walk around, or null. */
    public CrowdArea getFootprint()
    {
        return switch (this.type)
        {
            case STALL -> this.area(0.42D, 1.45D, 0.84D, false);
            case TABLE -> this.area(0D, 1.3D, 1.02D, false);
            case BARREL -> this.area(0D, 1.05D, 1.05D, true);
            case BAR -> this.area(0.8D, 1.7D, 1.16D, false);
            case CAMPFIRE -> this.area(0D, 1.75D, 1.75D, true);
            default -> this.area(0D, 0.35D, 0.35D, true);
        };
    }

    private CrowdArea area(double z, double halfX, double halfZ, boolean round)
    {
        return new CrowdArea(CrowdArea.AVOID, this.globalX(0D, z), this.y, this.globalZ(0D, z), halfX, halfZ, this.rightX, this.rightZ, 0D, round);
    }
}
