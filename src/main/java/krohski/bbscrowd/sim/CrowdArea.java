package krohski.bbscrowd.sim;

/** A box on the ground, turned about the vertical axis. */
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

    public final int type;
    public final double x;
    public final double y;
    public final double z;
    public final double halfX;
    public final double halfZ;
    public final double radius;

    /** The direction of the box's own X axis */
    private final double cos;
    private final double sin;

    public CrowdArea(int type, double x, double y, double z, double halfX, double halfZ, double cos, double sin, double radius)
    {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.halfX = Math.max(0.05D, halfX);
        this.halfZ = Math.max(0.05D, halfZ);
        this.cos = cos;
        this.sin = sin;
        this.radius = radius;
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
        return Math.abs(this.localX(x, z)) <= this.halfX + margin && Math.abs(this.localZ(x, z)) <= this.halfZ + margin;
    }

    /** Writes the closest position inside of the box. */
    public void clamp(double x, double z, double margin, double[] out)
    {
        double hx = Math.max(0.01D, this.halfX - margin);
        double hz = Math.max(0.01D, this.halfZ - margin);
        double lx = Math.max(-hx, Math.min(hx, this.localX(x, z)));
        double lz = Math.max(-hz, Math.min(hz, this.localZ(x, z)));

        out[0] = this.globalX(lx, lz);
        out[1] = this.globalZ(lx, lz);
    }

    /** Writes the closest position outside of the box. */
    public void eject(double x, double z, double margin, double[] out)
    {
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
