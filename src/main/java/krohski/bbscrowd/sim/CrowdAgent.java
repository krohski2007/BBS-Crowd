package krohski.bbscrowd.sim;

/** The state of one NPC. Plain fields only: checkpoints are made by copying it. */
public class CrowdAgent implements Cloneable
{
    public int index;
    /** Which crowd it is from, when there are several */
    public int crowd;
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
    /** The tick it started with that */
    public int modeStart;
    /** How far it goes in a tick at the pace of its mode, for the length of its strides */
    public float stride;

    /* Character */
    public double pace;
    public double lane;
    /** In a hurry when this is less than the share of those who are */
    public double haste;

    /* Coming and going */
    /** Goes up when somebody else takes the place of this NPC: another look, another pace */
    public int generation;
    /** The one it walks with, who leads the way, or -1 */
    public int friend = -1;
    /** Since when this one has been around */
    public int born;
    /** From 0, which is gone, to 1 */
    public float fade = 1F, prevFade = 1F;
    public boolean leaving;
    /** Away until this tick; 0 when it's there */
    public int hiddenUntil;
    public int leaveUntil;
    public int outside;

    /* Following a route */
    public int route;
    public double distance;
    public int direction = 1;
    public int turnCooldown;
    public int switchAfter;
    public int stopAfter;
    /** The place in the line, in the formation or around the thing to watch */
    public int slot = -1;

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

    /* Run into by someone */
    public int bumpUntil;
    public int bumpAfter;
    public int bumper = -1;

    /* A remark to a neighbour, or a gesture when there is no neighbour */
    public int chatUntil;
    public int chatAfter;
    public int chatWith = -1;
    public int listenUntil;
    public int listenTo = -1;

    /** Where to look while standing around */
    public boolean stares;
    public float stareYaw;

    public float glanceYaw;
    public float glancePitch;
    public double fleeX, fleeZ;
    public boolean flees;
    public int stuck;

    /* Around walls, see Wayfinder. The corners are never changed, so copies can share them */
    public double[] way;
    public int wayAt;
    public int wayCheck;
    public double wayX, wayZ;
    /** Back to its route, wherever it's told to go otherwise */
    public boolean detour;

    /* Rain */
    /** How far its umbrella is up, from 0 to 1 */
    public float cover, prevCover;
    public int shelterAfter;

    /* Through a door */
    /** Which one, counted from 1 */
    public int door;
    /** On the way in, which is out of sight */
    public boolean doorOut;
    /** Doesn't care about walls for a moment, as the door is still closed for everybody else */
    public boolean through;
    /** Has been kept away until now */
    public boolean waited;
    /** When it goes, once it's not wanted any more */
    public int goAt;
    /** Walks on past the end of the route until then */
    public int outro;

    /* Afraid of somebody, see Fear */
    public int fear;
    public int fearSince;
    public int fearUntil;
    public double fearX, fearZ;

    /* Shopping, see Place */
    /** Which place, counted from 1; the slot is where it stands there */
    public int shop;
    public int shopAfter;
    /** When it got there, or 0 */
    public int shopSince;
    /** What it has got there: the type of the place, counted from 1, and its goods */
    public int bought;

    /* Waiting on people, see Residents */
    /** What it's at, and since when */
    public int task;
    public int taskAt;
    /** Who has called, or who the keeper is busy with */
    public int client = -1;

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

    /** Something about this one that never changes, from 0 to 1: whether it carries an umbrella, for example. */
    public double getTrait(int which)
    {
        return (mix(this.index * 0x632BE59BD9B4E019L + this.generation * 0x2545F4914F6CDD1DL + this.crowd * 77L + which * 0x9E3779B97F4A7C15L) >>> 11) * 0x1.0p-53D;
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
