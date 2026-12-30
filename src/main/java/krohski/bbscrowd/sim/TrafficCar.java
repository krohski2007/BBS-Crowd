package krohski.bbscrowd.sim;

/** The state of one vehicle. Plain fields only: checkpoints are made by copying it. */
public class TrafficCar implements Cloneable
{
    public int index;
    public long random;
    /** Goes up when another one takes its place */
    public int generation;
    public int kind;

    public int route;
    /** 1 along the route, -1 against it */
    public int direction = 1;
    public int lane;
    /** Off the middle of the lane, for those that don't need all of it */
    public double drift;
    /** Along the route, always counted from its first point */
    public double distance;
    /** In blocks per tick */
    public double speed;
    public double pace = 1D;

    public double x, y, z, prevX, prevY, prevZ;
    public float yaw, prevYaw;
    /** Nose up is positive */
    public float pitch, prevPitch;
    /** To its right is positive */
    public float roll, prevRoll;
    /** How far it has gone since it came, which is what turns its wheels */
    public double way, prevWay;
    /** Where the front wheels point, in degrees to its right */
    public float steer, prevSteer;
    /** Its brake lights, from 0 to 1 */
    public float brake, prevBrake;
    public double frontY, backY;

    public float fade = 1F, prevFade = 1F;
    public int hiddenUntil;
    /** For how long it has been standing */
    public int waiting;

    public TrafficCar copy()
    {
        try
        {
            return (TrafficCar) this.clone();
        }
        catch (CloneNotSupportedException e)
        {
            throw new IllegalStateException(e);
        }
    }

    public double random()
    {
        this.random += 0x9E3779B97F4A7C15L;

        return (CrowdAgent.mix(this.random) >>> 11) * 0x1.0p-53D;
    }

    public double random(double min, double max)
    {
        return min + (max - min) * this.random();
    }
}
