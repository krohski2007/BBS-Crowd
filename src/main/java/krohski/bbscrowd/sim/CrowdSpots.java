package krohski.bbscrowd.sim;

import java.util.Arrays;

/**
 * Where people stand when they gather around something: rings with room between everyone, the next
 * one a bit further out and shifted, so that those behind can see past those in front.
 */
public class CrowdSpots
{
    private static final int MAX_RINGS = 40;

    public interface Filter
    {
        public boolean isAllowed(double x, double z);
    }

    private double[] xs = new double[0];
    private double[] zs = new double[0];
    private int[] rings = new int[0];
    private int size;
    private double[] key = new double[0];
    private Ground ground;

    public int size()
    {
        return this.size;
    }

    public double getX(int i)
    {
        return this.xs[i];
    }

    public double getZ(int i)
    {
        return this.zs[i];
    }

    public int getRing(int i)
    {
        return this.rings[i];
    }

    /** Work the spots out again if anything they depend on is different. */
    public void update(CrowdArea area, int count, CrowdInput input, Ground ground, Filter filter)
    {
        double[] key = this.createKey(area, count, input);

        if (this.ground == ground && Arrays.equals(this.key, key))
        {
            return;
        }

        this.key = key;
        this.ground = ground;
        this.size = 0;

        if (this.xs.length <= count)
        {
            this.xs = new double[count + 1];
            this.zs = new double[count + 1];
            this.rings = new int[count + 1];
        }

        double gap = Math.max(0.85D, input.spacing * 1.05D);
        double level = ground.find(area.x, area.y, area.z);

        if (Double.isNaN(level)) level = area.y;

        for (int ring = 0; ring < MAX_RINGS && this.size < count; ring++)
        {
            /* The middle stays free: that is where the thing to look at is */
            double a = Math.max(0.9D, area.halfX * 0.55D) + ring * gap;
            double b = Math.max(0.9D, area.halfZ * 0.55D) + ring * gap;
            double around = Math.PI * (3D * (a + b) - Math.sqrt((3D * a + b) * (a + 3D * b)));
            int places = Math.max(3, (int) Math.floor(around / gap));
            double angle = ring * 2.4D;
            double step = around / places;

            for (int i = 0; i < places && this.size < count; i++)
            {
                long look = CrowdAgent.mix(input.seed * 131L + ring * 7919L + i * 31L);
                double nudge = ((look & 255L) / 255D - 0.5D) * 0.3D * gap;
                double shift = ((look >> 8 & 255L) / 255D - 0.5D) * 0.25D * gap;
                double lx = Math.cos(angle) * (a + shift);
                double lz = Math.sin(angle) * (b + shift);
                double pace = Math.max(0.2D, Math.hypot(Math.sin(angle) * a, Math.cos(angle) * b));

                lx -= Math.sin(angle) * nudge;
                lz += Math.cos(angle) * nudge;
                /* The same way along the edge, not the same angle: ellipses would be crowded at their ends */
                angle += step / pace;

                double x = area.globalX(lx, lz);
                double z = area.globalZ(lx, lz);

                if (!filter.isAllowed(x, z)) continue;

                double floor = ground.find(x, level, z);

                if (Double.isNaN(floor) || Math.abs(floor - level) > 2D) continue;

                this.add(x, z, ring);
            }
        }

        if (this.size == 0)
        {
            this.add(area.x, area.z, 0);
        }
    }

    private void add(double x, double z, int ring)
    {
        this.xs[this.size] = x;
        this.zs[this.size] = z;
        this.rings[this.size] = ring;
        this.size += 1;
    }

    private double[] createKey(CrowdArea area, int count, CrowdInput input)
    {
        double[] key = new double[10 + input.areas.size() * 8];
        int i = 0;

        for (double value : new double[] {area.x, area.y, area.z, area.halfX, area.halfZ, area.globalX(1D, 0D), count, input.spacing, input.seed, input.areas.size()})
        {
            key[i++] = value;
        }

        for (CrowdArea other : input.areas)
        {
            if (other.type != CrowdArea.AVOID && other.type != CrowdArea.BOUNDS) continue;

            for (double value : new double[] {other.type, other.x, other.z, other.halfX, other.halfZ, other.globalX(1D, 0D), other.globalZ(1D, 0D), other.round ? 1D : 0D})
            {
                key[i++] = value;
            }
        }

        return key;
    }
}
