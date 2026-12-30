package krohski.bbscrowd.sim;

import java.util.Arrays;

/**
 * Who stands where in a hallway: small groups along the routes, close to the walls and turned to
 * each other, and here and there somebody waiting alone with the back to the wall.
 */
public class CrowdHall
{
    public static final int BOTH_SIDES = 0;
    public static final int RIGHT = 1;
    public static final int LEFT = 2;
    public static final int MIDDLE = 3;

    private double[] key = new double[0];
    private Ground ground;

    private double[] xs = new double[0];
    private double[] zs = new double[0];
    private double[] yaws = new double[0];
    private int[] firsts = new int[0];
    private int[] sizes = new int[0];

    private final double[] sample = new double[5];

    public double getX(int i)
    {
        return this.xs[i];
    }

    public double getZ(int i)
    {
        return this.zs[i];
    }

    public double getYaw(int i)
    {
        return this.yaws[i];
    }

    /** The first one of the group this place belongs to. */
    public int getFirst(int i)
    {
        return this.firsts[i];
    }

    public int getSize(int i)
    {
        return this.sizes[i];
    }

    public void update(CrowdInput input, int count, Ground ground)
    {
        double[] key = new double[7 + input.paths.size() * 7];
        int k = 0;

        key[k++] = count;
        key[k++] = input.seed;
        key[k++] = input.talkGroup;
        key[k++] = input.pathWidth;
        key[k++] = input.hallSide;
        key[k++] = input.aloneChance;
        key[k++] = input.paths.size();

        double total = 0D;

        for (CrowdPath path : input.paths)
        {
            total += path.getLength();
            key[k++] = path.getLength();

            for (int i = 0; i < 3; i++)
            {
                int at = (path.getSamples() - 1) * i / 2;

                key[k++] = path.getX(at);
                key[k++] = path.getZ(at) + path.getY(at) * 7D;
            }
        }

        if (this.ground == ground && Arrays.equals(key, this.key)) return;

        this.key = key;
        this.ground = ground;

        if (this.xs.length < count)
        {
            this.xs = new double[count];
            this.zs = new double[count];
            this.yaws = new double[count];
            this.firsts = new int[count];
            this.sizes = new int[count];
        }

        if (total <= 0D || count == 0) return;

        /* Who is with whom */
        int groups = 0;

        for (int i = 0; i < count; groups++)
        {
            long look = CrowdAgent.mix(input.seed * 613L + groups * 7919L + 17L);
            boolean alone = (look & 1023L) / 1023D < input.aloneChance;
            int size = alone ? 1 : 2 + (int) ((look >> 10 & 1023L) % Math.max(1, input.talkGroup - 1));

            size = Math.min(size, count - i);
            Arrays.fill(this.firsts, i, i + size, i);
            Arrays.fill(this.sizes, i, i + size, size);
            i += size;
        }

        int group = 0;

        for (int i = 0; i < count; i += this.sizes[i], group++)
        {
            long look = CrowdAgent.mix(input.seed * 977L + group * 104729L + 3L);
            double at = (group + 0.5D + ((look & 1023L) / 1023D - 0.5D) * 0.5D) / groups * total;
            int route = 0;

            while (route < input.paths.size() - 1 && at > input.paths.get(route).getLength())
            {
                at -= input.paths.get(route).getLength();
                route += 1;
            }

            double side = switch (input.hallSide)
            {
                case RIGHT -> 1D;
                case LEFT -> -1D;
                case MIDDLE -> 0D;
                default -> group % 2 == 0 ? 1D : -1D;
            };

            this.placeGroup(input.paths.get(route), at, side, i, this.sizes[i], input.pathWidth / 2D, look >> 12, ground);
        }
    }

    private void placeGroup(CrowdPath path, double at, double side, int first, int size, double half, long look, Ground ground)
    {
        path.sample(at, this.sample);

        double dirX = this.sample[3];
        double dirZ = this.sample[4];
        double radius = size < 3 ? 0.5D : 0.42D + size * 0.09D;
        double level = ground.find(this.sample[0], this.sample[1], this.sample[2]);
        double centerX = this.sample[0];
        double centerZ = this.sample[2];

        /* As close to the wall as there is a floor */
        for (double way = Math.max(0D, half - (size == 1 ? 0.3D : radius + 0.25D)); way > 0.1D && side != 0D; way -= 0.35D)
        {
            double x = this.sample[0] - dirZ * side * way;
            double z = this.sample[2] + dirX * side * way;
            double edge = size == 1 ? 0.3D : radius + 0.25D;
            double floor = ground.find(x - dirZ * side * edge, this.sample[1], z + dirX * side * edge);

            if (!Double.isNaN(floor) && (Double.isNaN(level) || Math.abs(floor - level) < 1.1D))
            {
                centerX = x;
                centerZ = z;

                break;
            }
        }

        /* Along the wall for two, in a half circle that is open to the hallway for more */
        double along = Math.atan2(dirZ, dirX);

        for (int i = 0; i < size; i++)
        {
            double nudge = ((look >> i * 5 & 31L) / 31D - 0.5D) * 0.3D;

            if (size == 1)
            {
                this.xs[first] = centerX;
                this.zs[first] = centerZ;
                this.yaws[first] = Math.toDegrees(Math.atan2(-dirZ * (side == 0D ? 1D : side), -dirX * (side == 0D ? 1D : side))) + nudge * 60D;

                continue;
            }

            double angle = along + (size == 2 ? i * Math.PI + nudge : i * Math.PI * 2D / size + nudge * 0.6D + (look & 7L) * 0.4D);

            this.xs[first + i] = centerX + Math.cos(angle) * radius;
            this.zs[first + i] = centerZ + Math.sin(angle) * radius;
            this.yaws[first + i] = Math.toDegrees(Math.atan2(Math.cos(angle), -Math.sin(angle)));
        }
    }
}
