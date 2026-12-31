package krohski.bbscrowd.sim;

/** Someone who isn't simulated but played: a replay that the others notice. Speeds are in blocks per tick. */
public record Star(double x, double y, double z, double velocityX, double velocityZ)
{
    public double speed()
    {
        return Math.hypot(this.velocityX, this.velocityZ);
    }

    /** Something to look at: its face. */
    public CrowdArea toFocus(double radius)
    {
        return new CrowdArea(CrowdArea.FOCUS, this.x, this.y + 1.6D, this.z, 0.5D, 0.5D, 1D, 0D, radius, true);
    }
}
