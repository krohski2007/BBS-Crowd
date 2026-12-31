package krohski.bbscrowd.sim;

/** What the simulation knows about the world: where a foot can stand. */
public interface Ground
{
    /** An endless floor: every NPC stays at the height it started at. */
    public static final Ground FLAT = new Ground()
    {
        @Override
        public double step(double x, double y, double z)
        {
            return y;
        }

        @Override
        public double find(double x, double y, double z)
        {
            return y;
        }
    };

    /** The height an NPC standing at {@code y} gets to by walking onto this spot, or NaN when it can't. */
    public double step(double x, double y, double z);

    /** How far what stands on this spot sticks up above {@code y}; 0 when there is nothing to hide behind. */
    public default double wall(double x, double y, double z)
    {
        return 0D;
    }

    /** Whether there is something overhead that keeps the rain off. */
    public default boolean isCovered(double x, double y, double z)
    {
        return false;
    }

    /** The floor closest to {@code y} at this spot, for placing an NPC; NaN when there is none around. */
    public double find(double x, double y, double z);
}
