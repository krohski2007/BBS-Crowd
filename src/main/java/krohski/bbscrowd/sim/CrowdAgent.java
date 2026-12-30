package krohski.bbscrowd.sim;

/** The state of one NPC. Plain fields only: checkpoints are made by copying it. */
public class CrowdAgent implements Cloneable
{
    public int index;
    public long random;

    /* Position and look, now and a tick ago */
    public double x, y, z;
    public double prevX, prevY, prevZ;
    public float yaw, prevYaw;
    public float headYaw, prevHeadYaw;
    public float headPitch, prevHeadPitch;

    public double velocityX, velocityZ;

    /* What it looks like it is doing */
    public CrowdMode mode = CrowdMode.IDLE;
    public int modeTicks;
    /** How far it goes in a tick at the pace of its mode, for the length of its strides */
    public float stride;

    /* Character */
    public double pace;
    public double lane;

    /* Following a route */
    public int route;
    public double distance;
    public int direction = 1;
    public int turnCooldown;

    /* Wandering */
    public int purpose;
    public boolean hasTarget;
    public double targetX, targetZ;
    public double homeX, homeZ;
    public int retarget;

    /* Timers, as the tick they end at */
    public int idleUntil;
    public int panicUntil;
    public int talkUntil;
    public int talkAfter;
    public int glanceUntil;

    public float glanceYaw;
    public float glancePitch;
    public double fleeX, fleeZ;
    public boolean flees;
    public int stuck;

    /* Talking: 0 is nobody, otherwise the number of the group */
    public int group;
    public double groupX, groupZ;
    public double slotX, slotZ;

    public CrowdAgent copy()
    {
        try
        {
            return (CrowdAgent) this.clone();
        }
        catch (CloneNotSupportedException e)
        {
            throw new IllegalStateException(e);
        }
    }

    /** SplitMix64: small, and the same on every machine. */
    public double random()
    {
        this.random += 0x9E3779B97F4A7C15L;

        return (mix(this.random) >>> 11) * 0x1.0p-53D;
    }

    public double random(double min, double max)
    {
        return min + (max - min) * this.random();
    }

    public static long mix(long value)
    {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;

        return value ^ (value >>> 31);
    }
}
