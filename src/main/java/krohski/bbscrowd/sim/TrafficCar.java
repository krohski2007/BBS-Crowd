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

    /** Off the road, see {@link Parking}: {@link #distance} is along this one then. Never changed, so copies can share it */
    public CrowdPath detour;
    /** Where on the road it has left, and where it gets back; NaN when it stays */
    public double detourFrom, detourTo;

    /** How far it has pulled over for someone with a siren, from 0 to 1 */
    public float aside;

    /** Its turn at the stripes until then */
    public int goUntil;

    /* Letting people on and off */
    /** The spot it has been to last, counted from 1 */
    public int served;
    public int dwellFrom;
    /** Stands there until then; 0 when it doesn't */
    public int dwellUntil;

    /* An accident */
    /** The spot it's going to happen at, counted from 1 */
    public int crash;
    /** Doesn't see what has just happened in front of it */
    public boolean rams;
    /** Since when it's a wreck; 0 when it isn't */
    public int wreckTick;
    public double slideX, slideZ;
    public float spin;
    public boolean towed;

    public boolean isWreck()
    {
        return this.wreckTick != 0;
    }

    /** Something about this one that never changes, from 0 to 1. */
    public double getTrait(int which)
    {
        return (CrowdAgent.mix(this.index * 0x632BE59BD9B4E019L + this.generation * 0x2545F4914F6CDD1DL + which * 0x9E3779B97F4A7C15L + 5L) >>> 11) * 0x1.0p-53D;
    }

    /** Where it is now is where it comes from. */
    public void keep()
    {
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevZ = this.z;
        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;
        this.prevRoll = this.roll;
        this.prevWay = this.way;
        this.prevSteer = this.steer;
        this.prevBrake = this.brake;
        this.prevFade = this.fade;
    }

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
