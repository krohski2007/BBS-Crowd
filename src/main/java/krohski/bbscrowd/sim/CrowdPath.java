package krohski.bbscrowd.sim;

import java.util.List;

/** A route, sampled into short pieces so that a distance along it can be turned into a position. */
public class CrowdPath
{
    private static final int SAMPLES = 12;

    private final double[] xs;
    private final double[] ys;
    private final double[] zs;
    private final double[] distances;
    public final boolean closed;

    /**
     * @param points the control points, as x, y and z
     * @param closed whether the end is connected back to the start
     * @param curved a smooth curve through the points, or straight lines between them
     */
    public CrowdPath(List<double[]> points, boolean closed, boolean curved)
    {
        int size = points.size();

        this.closed = closed && size > 2;

        int segments = this.closed ? size : size - 1;
        int samples = curved && size > 2 ? SAMPLES : 1;
        int total = segments * samples + 1;

        this.xs = new double[total];
        this.ys = new double[total];
        this.zs = new double[total];
        this.distances = new double[total];

        for (int i = 0; i < total; i++)
        {
            int segment = Math.min(i / samples, segments - 1);
            double f = (i - segment * samples) / (double) samples;
            double[] a = this.point(points, segment - 1);
            double[] b = this.point(points, segment);
            double[] c = this.point(points, segment + 1);
            double[] d = this.point(points, segment + 2);

            this.xs[i] = samples == 1 ? b[0] + (c[0] - b[0]) * f : spline(a[0], b[0], c[0], d[0], f);
            this.ys[i] = samples == 1 ? b[1] + (c[1] - b[1]) * f : spline(a[1], b[1], c[1], d[1], f);
            this.zs[i] = samples == 1 ? b[2] + (c[2] - b[2]) * f : spline(a[2], b[2], c[2], d[2], f);

            if (i > 0)
            {
                this.distances[i] = this.distances[i - 1] + Math.hypot(this.xs[i] - this.xs[i - 1], this.zs[i] - this.zs[i - 1]);
            }
        }
    }

    private double[] point(List<double[]> points, int index)
    {
        int size = points.size();

        return points.get(this.closed ? Math.floorMod(index, size) : Math.max(0, Math.min(size - 1, index)));
    }

    /** Catmull-Rom: passes through the control points themselves. */
    private static double spline(double a, double b, double c, double d, double t)
    {
        double t2 = t * t;
        double t3 = t2 * t;

        return 0.5D * (2D * b + (c - a) * t + (2D * a - 5D * b + 4D * c - d) * t2 + (3D * b - a - 3D * c + d) * t3);
    }

    public int getSamples()
    {
        return this.xs.length;
    }

    public double getX(int i)
    {
        return this.xs[i];
    }

    public double getY(int i)
    {
        return this.ys[i];
    }

    public double getZ(int i)
    {
        return this.zs[i];
    }

    public double getLength()
    {
        return this.distances[this.distances.length - 1];
    }

    public double wrap(double s)
    {
        double length = this.getLength();

        if (this.closed)
        {
            s %= length;

            return s < 0D ? s + length : s;
        }

        return Math.max(0D, Math.min(length, s));
    }

    /** Writes the position (0 to 2) and the horizontal direction (3 and 4) at given distance. */
    public void sample(double s, double[] out)
    {
        s = this.wrap(s);

        int low = 0;
        int high = this.distances.length - 1;

        while (high - low > 1)
        {
            int middle = (low + high) >>> 1;

            if (this.distances[middle] <= s) low = middle;
            else high = middle;
        }

        double piece = this.distances[high] - this.distances[low];
        double f = piece <= 1.0E-6D ? 0D : (s - this.distances[low]) / piece;
        double dx = this.xs[high] - this.xs[low];
        double dz = this.zs[high] - this.zs[low];
        double length = Math.hypot(dx, dz);

        out[0] = this.xs[low] + dx * f;
        out[1] = this.ys[low] + (this.ys[high] - this.ys[low]) * f;
        out[2] = this.zs[low] + dz * f;
        out[3] = length <= 1.0E-6D ? 0D : dx / length;
        out[4] = length <= 1.0E-6D ? 1D : dz / length;
    }

    /** The distance along the path of its point closest to the given position. */
    public double project(double x, double z)
    {
        double best = Double.MAX_VALUE;
        double result = 0D;

        for (int i = 1; i < this.xs.length; i++)
        {
            double dx = this.xs[i] - this.xs[i - 1];
            double dz = this.zs[i] - this.zs[i - 1];
            double length = dx * dx + dz * dz;
            double f = length <= 1.0E-9D ? 0D : ((x - this.xs[i - 1]) * dx + (z - this.zs[i - 1]) * dz) / length;

            f = Math.max(0D, Math.min(1D, f));

            double ox = this.xs[i - 1] + dx * f - x;
            double oz = this.zs[i - 1] + dz * f - z;
            double distance = ox * ox + oz * oz;

            if (distance < best)
            {
                best = distance;
                result = this.distances[i - 1] + (this.distances[i] - this.distances[i - 1]) * f;
            }
        }

        return result;
    }
}
