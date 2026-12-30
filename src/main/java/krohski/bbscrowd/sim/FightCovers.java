package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Places to hide at: behind blocks of the world, and behind crates that come with the fight. */
public class FightCovers
{
    public static final int CRATE = 0;
    public static final int CRATES = 1;
    public static final int BARREL = 2;
    public static final int SANDBAGS = 3;

    /** @param yaw where its front is, in degrees */
    public record Prop(int kind, double x, double y, double z, float yaw)
    {
        public boolean isLow()
        {
            return this.kind != CRATES;
        }

        public double getRadius()
        {
            return this.kind == SANDBAGS ? 0.8D : 0.6D;
        }
    }

    /** Where to stand, and where to step out to for a shot. */
    public record Spot(double x, double z, boolean low, double peekX, double peekZ)
    {}

    public final List<Prop> props = new ArrayList<>();
    public final List<List<Spot>> spots = List.of(new ArrayList<>(), new ArrayList<>());

    private double[] key = new double[0];

    public void clear()
    {
        this.key = new double[0];
    }

    /** Only when something has moved. */
    public void update(FightInput input, Ground ground, double dirX, double dirZ, double distance)
    {
        FightInput.Side a = input.sides[0];
        FightInput.Side b = input.sides[1];
        double[] key = {a.x, a.y, a.z, b.x, b.y, b.z, input.width, input.covers, input.seed, input.style};

        if (Arrays.equals(this.key, key)) return;

        this.key = key;
        this.props.clear();

        for (List<Spot> spots : this.spots) spots.clear();

        if (input.style != FightInput.SHOOTOUT) return;

        for (int side = 0; side < 2; side++)
        {
            this.placeProps(input, ground, side, side == 0 ? dirX : -dirX, side == 0 ? dirZ : -dirZ, distance);
        }

        for (int side = 0; side < 2; side++)
        {
            this.findSpots(input, ground, side, side == 0 ? dirX : -dirX, side == 0 ? dirZ : -dirZ, distance);
        }
    }

    private static double random(long seed, int index)
    {
        return (CrowdAgent.mix(seed * 0x9E3779B97F4A7C15L + index * 0xD1B54A32D192ED03L + 5L) >>> 11) * 0x1.0p-53D;
    }

    private void placeProps(FightInput input, Ground ground, int side, double dirX, double dirZ, double distance)
    {
        int count = side == 0 ? (input.covers + 1) / 2 : input.covers / 2;
        FightInput.Side own = input.sides[side];
        double width = Math.max(input.width, count * 1.3D);

        for (int i = 0; i < count; i++)
        {
            int number = side * 1000 + i * 10;
            double across = count == 1 ? 0D : ((i + 0.5D) / count - 0.5D) * width + (random(input.seed, number) - 0.5D) * width / count * 0.4D;
            /* Every other one further ahead, so nobody hides behind somebody else's crate */
            double ahead = Math.min(distance * 0.3D, 1.2D + (i % 2) * 2.4D + random(input.seed, number + 1) * 0.8D);
            double x = own.x + dirX * ahead - dirZ * across;
            double z = own.z + dirZ * ahead + dirX * across;
            double y = ground.find(x, own.y, z);

            if (Double.isNaN(y) || Math.abs(y - own.y) > 3D) continue;

            double pick = random(input.seed, number + 2);
            int kind = pick < 0.34D ? CRATE : pick < 0.58D ? CRATES : pick < 0.74D ? BARREL : SANDBAGS;
            float yaw = (float) (Math.toDegrees(Math.atan2(-dirX, dirZ)) + (random(input.seed, number + 3) - 0.5D) * (kind == SANDBAGS ? 16D : 40D));

            this.props.add(new Prop(kind, x, y, z, yaw));
        }
    }

    private void findSpots(FightInput input, Ground ground, int side, double dirX, double dirZ, double distance)
    {
        List<Spot> spots = this.spots.get(side);
        FightInput.Side own = input.sides[side];

        for (Prop prop : this.props)
        {
            double ahead = (prop.x() - own.x) * dirX + (prop.z() - own.z) * dirZ;

            /* The ones over there are for the others */
            if (ahead > distance / 2D) continue;

            double back = prop.getRadius() + 0.45D;
            double x = prop.x() - dirX * back;
            double z = prop.z() - dirZ * back;
            double step = prop.isLow() ? 0D : 0.95D;
            double way = random(input.seed, (int) Math.round(prop.x() * 7D + prop.z() * 13D)) < 0.5D ? 1D : -1D;

            if (!Double.isNaN(ground.step(x, prop.y(), z))) spots.add(new Spot(x, z, prop.isLow(), x - dirZ * step * way, z + dirX * step * way));
        }

        /* Blocks: anything that reaches at least to the hips, on the side of the enemy */
        int range = (int) Math.ceil(Math.max(input.width / 2D + 3D, 7D));
        int nearX = Math.abs(dirX) > 0.38D ? (int) Math.signum(dirX) : 0;
        int nearZ = Math.abs(dirZ) > 0.38D ? (int) Math.signum(dirZ) : 0;

        if (ground == Ground.FLAT) return;

        for (int i = -range; i <= range; i++)
        {
            for (int j = -range; j <= range; j++)
            {
                double x = Math.floor(own.x) + i + 0.5D;
                double z = Math.floor(own.z) + j + 0.5D;
                double ahead = (x - own.x) * dirX + (z - own.z) * dirZ;

                if (ahead > distance * 0.42D || Math.hypot(x - own.x, z - own.z) > range) continue;

                double y = ground.find(x, own.y, z);

                if (Double.isNaN(y) || Math.abs(y - own.y) > 2.5D) continue;

                /* Straight ahead rather than around a corner */
                int[][] sides = Math.abs(dirX) > Math.abs(dirZ) ? new int[][] {{nearX, 0}, {0, nearZ}} : new int[][] {{0, nearZ}, {nearX, 0}};

                for (int[] next : sides)
                {
                    if (next[0] == 0 && next[1] == 0) continue;

                    double wall = ground.wall(x + next[0], y, z + next[1]);

                    if (wall < 0.75D) continue;

                    if (wall < 1.55D)
                    {
                        spots.add(new Spot(x, z, true, x, z));

                        break;
                    }

                    /* Too high to look over: there has to be a side to step out to */
                    boolean found = false;

                    for (int way : new int[] {1, -1})
                    {
                        double peekX = x - next[1] * way;
                        double peekZ = z + next[0] * way;

                        if (Double.isNaN(ground.step(peekX, y, peekZ)) || ground.wall(peekX + next[0], y, peekZ + next[1]) > 0.75D) continue;

                        spots.add(new Spot(x, z, false, peekX, peekZ));
                        found = true;

                        break;
                    }

                    if (found) break;
                }
            }
        }
    }
}
