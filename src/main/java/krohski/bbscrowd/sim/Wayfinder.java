package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Finds the way around houses and walls. It only gets to work when the straight line is blocked, and
 * looks at the blocks one by one from there, up to a certain distance.
 */
public class Wayfinder
{
    /** Whatever else can't be walked on */
    public interface Blocked
    {
        public boolean test(double x, double z);
    }

    /** How many blocks away it still finds a way, and how many it looks at for that */
    private static final int REACH = 26;
    private static final int SIZE = REACH * 2 + 1;
    private static final int LIMIT = 1100;
    /** How many ways are looked for in one tick at most: the others wait for the next one */
    private static final int SEARCHES = 3;
    private static final double SIGHT = 12D;

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DZ = {0, 0, 1, -1, 1, -1, 1, -1};

    private final double[] costs = new double[SIZE * SIZE];
    private final double[] heights = new double[SIZE * SIZE];
    private final int[] from = new int[SIZE * SIZE];
    private final boolean[] done = new boolean[SIZE * SIZE];

    private int[] heap = new int[1024];
    private double[] order = new double[1024];
    private int heapSize;

    private int tick = Integer.MIN_VALUE;
    private int searches;

    /** Whether a new way may be looked for in this tick. */
    private boolean mayLook(int tick)
    {
        if (this.tick != tick)
        {
            this.tick = tick;
            this.searches = 0;
        }

        return this.searches < SEARCHES;
    }

    /**
     * Where to head for on the way to a place.
     *
     * @param out the position; the place itself when nothing is in between
     */
    public void steer(CrowdAgent agent, int tick, double x, double z, Ground ground, Blocked avoid, double[] out)
    {
        out[0] = x;
        out[1] = z;

        if (ground == Ground.FLAT) return;

        if (agent.way != null && (agent.detour || Math.hypot(agent.wayX - x, agent.wayZ - z) > 2D))
        {
            /* On its way to somewhere else */
            agent.way = null;
            agent.wayCheck = Math.min(agent.wayCheck, tick);
        }

        if (tick >= agent.wayCheck && Math.hypot(x - agent.x, z - agent.z) > 0.8D)
        {
            agent.wayCheck = tick + 9 + agent.index % 4;

            if (this.isFree(agent.x, agent.y, agent.z, x, z, ground, avoid))
            {
                agent.way = null;
            }
            else if (agent.way == null)
            {
                this.look(agent, tick, x, z, ground, avoid, false);
            }
        }

        this.follow(agent, ground, avoid, out);
    }

    /** Look for a way to a place, unless there is no time for it. */
    public boolean look(CrowdAgent agent, int tick, double x, double z, Ground ground, Blocked avoid, boolean detour)
    {
        if (!this.mayLook(tick))
        {
            agent.wayCheck = tick + 1;

            return false;
        }

        this.searches += 1;
        agent.way = this.find(agent.x, agent.y, agent.z, x, z, ground, avoid);
        agent.wayAt = 0;
        agent.wayX = x;
        agent.wayZ = z;
        agent.detour = detour && agent.way != null;

        /* No use in trying again right away */
        if (agent.way == null) agent.wayCheck = tick + 50 + agent.index % 10;

        return agent.way != null;
    }

    /** Writes the next corner of the way, when there is one; returns whether there was. */
    public boolean follow(CrowdAgent agent, Ground ground, Blocked avoid, double[] out)
    {
        while (agent.way != null)
        {
            double x = agent.way[agent.wayAt * 2];
            double z = agent.way[agent.wayAt * 2 + 1];
            boolean last = agent.wayAt * 2 + 2 >= agent.way.length;

            if (Math.hypot(x - agent.x, z - agent.z) > (last ? 0.45D : 0.3D))
            {
                out[0] = x;
                out[1] = z;

                return true;
            }

            if (last) agent.way = null;
            else agent.wayAt += 1;
        }

        agent.detour = false;

        return false;
    }

    /** Whether one can walk there in a straight line, as far as one can see. */
    public boolean isFree(double x, double y, double z, double toX, double toZ, Ground ground, Blocked avoid)
    {
        double distance = Math.hypot(toX - x, toZ - z);
        int steps = (int) Math.ceil(Math.min(SIGHT, distance) / 0.4D);

        if (distance < 1.0E-6D) return true;

        double dx = (toX - x) / distance * 0.4D;
        double dz = (toZ - z) / distance * 0.4D;

        for (int i = 1; i <= steps; i++)
        {
            double nx = i * 0.4D >= distance ? toX : x + dx * i;
            double nz = i * 0.4D >= distance ? toZ : z + dz * i;

            y = ground.step(nx, y, nz);

            if (Double.isNaN(y) || avoid != null && avoid.test(nx, nz)) return false;
        }

        return true;
    }

    /** @return the corners of the way as x and z, or null when there is none */
    private double[] find(double x, double y, double z, double toX, double toZ, Ground ground, Blocked avoid)
    {
        int originX = (int) Math.floor(x) - REACH;
        int originZ = (int) Math.floor(z) - REACH;
        double goalX = Math.floor(toX) + 0.5D;
        double goalZ = Math.floor(toZ) + 0.5D;
        int start = REACH * SIZE + REACH;
        int best = start;
        double closest = Math.hypot(goalX - x, goalZ - z);
        double before = closest;

        Arrays.fill(this.costs, Double.MAX_VALUE);
        Arrays.fill(this.done, false);
        this.heapSize = 0;
        this.costs[start] = 0D;
        this.heights[start] = y;
        this.from[start] = -1;
        this.push(start, closest);

        for (int n = 0; n < LIMIT && this.heapSize > 0; n++)
        {
            int at = this.pop();

            if (this.done[at])
            {
                n -= 1;

                continue;
            }

            this.done[at] = true;

            int cx = at / SIZE;
            int cz = at % SIZE;
            double px = originX + cx + 0.5D;
            double pz = originZ + cz + 0.5D;
            double left = Math.hypot(goalX - px, goalZ - pz);

            if (left < closest - 1.0E-6D)
            {
                closest = left;
                best = at;
            }

            if (left < 0.1D) break;

            boolean[] open = new boolean[4];
            double tight = 0D;

            for (int i = 0; i < 8; i++)
            {
                int nx = cx + DX[i];
                int nz = cz + DZ[i];

                if (nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE) continue;

                /* Not through a corner: both sides of it have to be free */
                if (i >= 4 && !(open[DX[i] > 0 ? 0 : 1] && open[DZ[i] > 0 ? 2 : 3])) continue;

                int next = nx * SIZE + nz;
                double wx = originX + nx + 0.5D;
                double wz = originZ + nz + 0.5D;
                double floor = ground.step(wx, this.heights[at], wz);

                if (Double.isNaN(floor) || avoid != null && avoid.test(wx, wz))
                {
                    if (i < 4) tight = 0.35D;

                    continue;
                }

                if (i < 4) open[i] = true;
                if (this.done[next]) continue;

                /* Rather not along the walls, nor up and down all the time */
                double cost = this.costs[at] + (i < 4 ? 1D : 1.4143D) + tight + Math.abs(floor - this.heights[at]) * 0.6D;

                if (cost < this.costs[next] - 1.0E-9D)
                {
                    this.costs[next] = cost;
                    this.heights[next] = floor;
                    this.from[next] = at;
                    this.push(next, cost + Math.hypot(goalX - wx, goalZ - wz));
                }
            }
        }

        if (best == start || closest > before - 1.5D && closest > 1.5D) return null;

        List<double[]> way = new ArrayList<>();

        for (int at = best; at != -1; at = this.from[at])
        {
            way.add(0, new double[] {originX + at / SIZE + 0.5D, this.heights[at], originZ + at % SIZE + 0.5D});
        }

        way.set(0, new double[] {x, y, z});

        /* All the way to the place itself, and not just to the middle of its block */
        if (closest < 0.1D) way.add(new double[] {toX, this.heights[best], toZ});

        return this.straighten(way, ground, avoid);
    }

    /** Only the corners that are needed. */
    private double[] straighten(List<double[]> way, Ground ground, Blocked avoid)
    {
        List<double[]> corners = new ArrayList<>();
        int at = 0;

        while (at < way.size() - 1)
        {
            double[] a = way.get(at);
            int next = at + 1;

            for (int i = Math.min(way.size() - 1, at + 14); i > at + 1; i--)
            {
                double[] b = way.get(i);

                if (this.isWide(a, b, ground, avoid))
                {
                    next = i;

                    break;
                }
            }

            corners.add(way.get(next));
            at = next;
        }

        double[] out = new double[corners.size() * 2];

        for (int i = 0; i < corners.size(); i++)
        {
            out[i * 2] = corners.get(i)[0];
            out[i * 2 + 1] = corners.get(i)[2];
        }

        return out;
    }

    /** Whether a whole body gets through there. */
    private boolean isWide(double[] a, double[] b, Ground ground, Blocked avoid)
    {
        double distance = Math.max(1.0E-6D, Math.hypot(b[0] - a[0], b[2] - a[2]));

        if (distance > SIGHT) return false;

        double sideX = -(b[2] - a[2]) / distance * 0.3D;
        double sideZ = (b[0] - a[0]) / distance * 0.3D;

        for (int i = -1; i <= 1; i++)
        {
            if (!this.isFree(a[0] + sideX * i, a[1], a[2] + sideZ * i, b[0] + sideX * i, b[2] + sideZ * i, ground, avoid)) return false;
        }

        return true;
    }

    private void push(int value, double priority)
    {
        if (this.heapSize == this.heap.length)
        {
            this.heap = Arrays.copyOf(this.heap, this.heapSize * 2);
            this.order = Arrays.copyOf(this.order, this.heapSize * 2);
        }

        int i = this.heapSize++;

        while (i > 0)
        {
            int parent = (i - 1) / 2;

            if (this.order[parent] <= priority) break;

            this.heap[i] = this.heap[parent];
            this.order[i] = this.order[parent];
            i = parent;
        }

        this.heap[i] = value;
        this.order[i] = priority;
    }

    private int pop()
    {
        int result = this.heap[0];
        int value = this.heap[--this.heapSize];
        double priority = this.order[this.heapSize];
        int i = 0;

        while (i * 2 + 1 < this.heapSize)
        {
            int child = i * 2 + 1;

            if (child + 1 < this.heapSize && this.order[child + 1] < this.order[child]) child += 1;
            if (this.order[child] >= priority) break;

            this.heap[i] = this.heap[child];
            this.order[i] = this.order[child];
            i = child;
        }

        this.heap[i] = value;
        this.order[i] = priority;

        return result;
    }
}
