package krohski.bbscrowd.sim;

/** A box or a circle on the ground, turned about the vertical axis. */
public class CrowdArea
{
    /** NPCs stay inside of it */
    public static final int BOUNDS = 0;
    /** NPCs walk around it */
    public static final int AVOID = 1;
    /** NPCs come here when told to gather */
    public static final int GATHER = 2;
    /** NPCs run away from it */
    public static final int DANGER = 3;
    /** NPCs look at it */
    public static final int FOCUS = 4;
    /** NPCs are afraid of whoever this belongs to, see {@link Fear} */
    public static final int FEAR = 5;

    public final int type;
    public final double x;
    public final double y;
    public final double z;
    public final double halfX;
    public final double halfZ;
    public final double radius;
    /** A circle, as wide as {@link #halfX} */
    public final boolean round;

    /** The direction of the box's own X axis */
    private final double cos;
    private final double sin;

    public CrowdArea(int type, double x, double y, double z, double halfX, double halfZ, double cos, double sin, double radius)
    {
        this(type, x, y, z, halfX, halfZ, cos, sin, radius, false);
    }

    public CrowdArea(int type, double x, double y, double z, double halfX, double halfZ, double cos, double sin, double radius, boolean round)
    {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.halfX = Math.max(0.05D, halfX);
        this.halfZ = round ? this.halfX : Math.max(0.05D, halfZ);
        this.cos = cos;
        this.sin = sin;
        this.radius = radius;
        this.round = round;
    }

    public double localX(double x, double z)
    {
        return (x - this.x) * this.cos + (z - this.z) * this.sin;
    }

    public double localZ(double x, double z)
    {
        return (z - this.z) * this.cos - (x - this.x) * this.sin;
    }

    public double globalX(double lx, double lz)
    {
        return this.x + lx * this.cos - lz * this.sin;
    }

    public double globalZ(double lx, double lz)
    {
        return this.z + lx * this.sin + lz * this.cos;
    }

    public boolean contains(double x, double z, double margin)
    {
        if (this.round) return Math.hypot(x - this.x, z - this.z) <= this.halfX + margin;

        return Math.abs(this.localX(x, z)) <= this.halfX + margin && Math.abs(this.localZ(x, z)) <= this.halfZ + margin;
    }

    /** Writes the closest position inside. */
    public void clamp(double x, double z, double margin, double[] out)
    {
        if (this.round)
        {
            double distance = Math.hypot(x - this.x, z - this.z);

            this.pull(x, z, distance, Math.min(distance, Math.max(0.01D, this.halfX - margin)), out);

            return;
        }

        double hx = Math.max(0.01D, this.halfX - margin);
        double hz = Math.max(0.01D, this.halfZ - margin);
        double lx = Math.max(-hx, Math.min(hx, this.localX(x, z)));
        double lz = Math.max(-hz, Math.min(hz, this.localZ(x, z)));

        out[0] = this.globalX(lx, lz);
        out[1] = this.globalZ(lx, lz);
    }

    /** Writes the position at another distance from the middle. */
    private void pull(double x, double z, double distance, double wanted, double[] out)
    {
        double scale = distance < 1.0E-6D ? 0D : wanted / distance;

        out[0] = this.x + (x - this.x) * scale + (scale == 0D ? wanted : 0D);
        out[1] = this.z + (z - this.z) * scale;
    }

    /** Writes the closest position on the edge. */
    public void edge(double x, double z, double margin, double[] out)
    {
        if (this.round)
        {
            this.pull(x, z, Math.hypot(x - this.x, z - this.z), Math.max(0.01D, this.halfX - margin), out);
        }
        else
        {
            this.eject(x, z, -margin, out);
        }
    }

    /** Writes the closest position outside. */
    public void eject(double x, double z, double margin, double[] out)
    {
        if (this.round)
        {
            this.pull(x, z, Math.hypot(x - this.x, z - this.z), this.halfX + margin, out);

            return;
        }

        double lx = this.localX(x, z);
        double lz = this.localZ(x, z);
        double hx = this.halfX + margin;
        double hz = this.halfZ + margin;

        if (hx - Math.abs(lx) < hz - Math.abs(lz)) lx = lx < 0D ? -hx : hx;
        else lz = lz < 0D ? -hz : hz;

        out[0] = this.globalX(lx, lz);
        out[1] = this.globalZ(lx, lz);
    }
}
