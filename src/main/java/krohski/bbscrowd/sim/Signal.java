package krohski.bbscrowd.sim;

/**
 * A place to cross a road at.
 *
 * @param dirX the way people walk over it, together with {@code dirZ}
 * @param halfLength from the middle of the road to its edge
 * @param halfWidth half of how wide the stripes are
 * @param walk whether people may start to cross
 */
public record Signal(double x, double y, double z, double dirX, double dirZ, double halfLength, double halfWidth, boolean walk)
{}
