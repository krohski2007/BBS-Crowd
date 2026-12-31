package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.Ground;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/** Reads the floor out of the blocks of a world. */
public class WorldGround implements Ground
{
    /** A block up at most, and not off anything higher than this */
    private static final double STEP = 1.05D;
    private static final double DROP = 3.2D;

    private final World world;
    private final BlockPos.Mutable pos = new BlockPos.Mutable();

    public WorldGround(World world)
    {
        this.world = world;
    }

    public World getWorld()
    {
        return this.world;
    }

    @Override
    public double step(double x, double y, double z)
    {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int lowest = (int) Math.floor(y - DROP);

        for (int by = (int) Math.floor(y + STEP); by >= lowest; by--)
        {
            double top = this.getTop(bx, by, bz);

            if (top == Double.POSITIVE_INFINITY) return y;
            if (Double.isNaN(top)) continue;
            if (top > y + STEP || top < y - DROP) return Double.NaN;

            return this.hasRoom(bx, top, bz) ? top : Double.NaN;
        }

        return Double.NaN;
    }

    @Override
    public double find(double x, double y, double z)
    {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int start = (int) Math.floor(y + 0.01D);
        double best = Double.NaN;

        for (int by = start + 8; by >= start - 16; by--)
        {
            double top = this.getTop(bx, by, bz);

            if (top == Double.POSITIVE_INFINITY) return y;
            if (Double.isNaN(top) || !this.hasRoom(bx, top, bz)) continue;

            if (Double.isNaN(best) || Math.abs(top - y) < Math.abs(best - y))
            {
                best = top;
            }
        }

        return best;
    }

    @Override
    public double wall(double x, double y, double z)
    {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        double height = 0D;

        for (int by = (int) Math.floor(y + 0.01D); by < y + 3D; by++)
        {
            double top = this.getTop(bx, by, bz);

            if (Double.isNaN(top) || top == Double.POSITIVE_INFINITY || top <= y + 0.01D) break;

            height = top - y;
        }

        return height;
    }

    @Override
    public boolean isCovered(double x, double y, double z)
    {
        return this.world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)) > y + 1.9D;
    }

    /** The top of what stands in this block: NaN for nothing, infinity where the world isn't loaded. */
    private double getTop(int x, int y, int z)
    {
        BlockState state = Doorways.getReal(this.world, this.pos.set(x, y, z), this.world.getBlockState(this.pos));

        if (state.isOf(Blocks.VOID_AIR) && y >= this.world.getBottomY() && y < this.world.getTopY())
        {
            return Double.POSITIVE_INFINITY;
        }

        if (state.isAir())
        {
            return Double.NaN;
        }

        VoxelShape shape = state.getCollisionShape(this.world, this.pos);

        return shape.isEmpty() ? Double.NaN : y + shape.getMax(Direction.Axis.Y);
    }

    /** Whether a body fits above this height. */
    private boolean hasRoom(int x, double floor, int z)
    {
        int low = (int) Math.floor(floor + 0.01D);
        int high = (int) Math.floor(floor + 1.7D);

        for (int y = low; y <= high; y++)
        {
            double top = this.getTop(x, y, z);

            if (!Double.isNaN(top) && top != Double.POSITIVE_INFINITY && top > floor + 0.01D) return false;
        }

        return true;
    }
}
