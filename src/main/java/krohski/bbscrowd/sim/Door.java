package krohski.bbscrowd.sim;

/**
 * Where people come from and go to: a door, a gate, or the end of some stairs.
 *
 * @param dirX the way in, away from where the crowd is
 * @param depth how far behind it there is room to disappear
 */
public record Door(double x, double y, double z, double dirX, double dirZ, double depth, boolean opens)
{
    /** In front of it */
    public static final double FRONT = 0.95D;

    public double frontX()
    {
        return this.x - this.dirX * FRONT;
    }

    public double frontZ()
    {
        return this.z - this.dirZ * FRONT;
    }

    public double backX()
    {
        return this.x + this.dirX * this.depth;
    }

    public double backZ()
    {
        return this.z + this.dirZ * this.depth;
    }

    /** Whether someone who is on the way through has got so close that it has to be open. */
    public boolean isClose(double x, double z)
    {
        return Math.hypot(x - this.x, z - this.z) < 1.25D;
    }
}
