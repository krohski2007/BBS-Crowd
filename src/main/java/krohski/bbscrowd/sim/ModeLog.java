package krohski.bbscrowd.sim;

import java.util.Arrays;

/** When an NPC started doing what. Its animation is rebuilt from this after a jump in time. */
public class ModeLog
{
    private int[] ticks = new int[8];
    private float[] strides = new float[8];
    private CrowdMode[] modes = new CrowdMode[8];
    private int[] takes = new int[8];
    private int size;

    /**
     * Ticks that are already known are left alone, as going over them again gives the same result.
     *
     * @param take which take of the animation it has to be, or -1 when that's up to the looks
     */
    public void put(int tick, CrowdMode mode, float stride, int take)
    {
        int last = this.size - 1;

        if (last >= 0 && (tick <= this.ticks[last] || this.modes[last] == mode && this.takes[last] == take && (!mode.moving || this.strides[last] == stride)))
        {
            return;
        }

        if (this.size == this.ticks.length)
        {
            this.ticks = Arrays.copyOf(this.ticks, this.size * 2);
            this.strides = Arrays.copyOf(this.strides, this.size * 2);
            this.modes = Arrays.copyOf(this.modes, this.size * 2);
            this.takes = Arrays.copyOf(this.takes, this.size * 2);
        }

        this.ticks[this.size] = tick;
        this.strides[this.size] = stride;
        this.modes[this.size] = mode;
        this.takes[this.size] = take;
        this.size += 1;
    }

    /** The entry in effect at given tick. */
    public int find(int tick)
    {
        int low = 0;
        int high = this.size - 1;

        while (low < high)
        {
            int middle = (low + high + 1) >>> 1;

            if (this.ticks[middle] <= tick) low = middle;
            else high = middle - 1;
        }

        return low;
    }

    /**
     * The entry an animation has to be replayed from to look right at given entry: the beginning of
     * the walk it is a part of, and the entry before that for the transition into it.
     */
    public int findStart(int entry)
    {
        while (entry > 0 && this.modes[entry].moving && this.modes[entry - 1].moving)
        {
            entry -= 1;
        }

        return Math.max(0, entry - 1);
    }

    public int getSize()
    {
        return this.size;
    }

    public int getTick(int entry)
    {
        return this.ticks[entry];
    }

    public CrowdMode getMode(int entry)
    {
        return this.modes[entry];
    }

    public int getTake(int entry)
    {
        return this.takes[entry];
    }

    public float getStride(int entry)
    {
        return this.strides[entry];
    }
}
