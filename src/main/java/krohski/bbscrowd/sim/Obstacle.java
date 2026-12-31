package krohski.bbscrowd.sim;

/**
 * Something of another feature that takes up space: a car, or someone who fights.
 *
 * @param dirX where its front is, together with {@code dirZ}
 * @param speed how fast it goes that way, in blocks per tick
 * @param vehicle whether to get out of its way, instead of walking around it
 * @param siren whether everyone makes way for it, other cars included
 */
public record Obstacle(double x, double y, double z, double dirX, double dirZ, double halfLength, double halfWidth, double speed, boolean vehicle, boolean siren)
{
    public Obstacle(double x, double y, double z, double dirX, double dirZ, double halfLength, double halfWidth, double speed, boolean vehicle)
    {
        this(x, y, z, dirX, dirZ, halfLength, halfWidth, speed, vehicle, false);
    }
}
