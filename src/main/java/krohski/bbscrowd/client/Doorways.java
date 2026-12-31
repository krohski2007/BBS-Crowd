package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdPath;
import krohski.bbscrowd.sim.Door;
import krohski.bbscrowd.sim.Ground;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The doors people walk through: finds them in the world, and opens them on screen.
 *
 * <p>The world itself stays the way it is. What is open is only open for this client, and closes again
 * as soon as nobody asks for it any more.</p>
 */
public class Doorways
{
    /** How many are found by themselves at most */
    private static final int MOST = 24;
    /** How far a marker may be off, in blocks */
    private static final int SNAP = 2;
    /** There can be a few ticks between two frames of a video */
    private static final int PATIENCE = 14;

    private static final Map<BlockPos, Held> OPEN = new HashMap<>();
    private static int clock;

    private static class Held
    {
        private final World world;
        private final BlockState before;
        private final BlockState after;
        private int last;

        private Held(World world, BlockState before, BlockState after)
        {
            this.world = world;
            this.before = before;
            this.after = after;
        }
    }

    /** Where a marker is, and whether that one opens. */
    public record Marker(double x, double y, double z, boolean opens)
    {}

    private double[] key = new double[0];
    private World world;
    private List<Door> doors = List.of();

    /** They have to be looked for again, as something about the film has changed. */
    public void reset()
    {
        this.key = new double[0];
        this.world = null;
    }

    /**
     * @param width how far from a route the walls are, or a negative number to only go by the markers
     */
    public List<Door> get(World world, Ground ground, List<Marker> markers, List<CrowdPath> paths, double width, double x, double z)
    {
        double[] key = new double[4 + markers.size() * 4 + paths.size() * 7];
        int k = 0;

        key[k++] = width;
        key[k++] = x;
        key[k++] = z;
        key[k++] = markers.size();

        for (Marker marker : markers)
        {
            key[k++] = marker.x();
            key[k++] = marker.y();
            key[k++] = marker.z();
            key[k++] = marker.opens() ? 1D : 0D;
        }

        for (CrowdPath path : paths)
        {
            int last = path.getSamples() - 1;

            key[k++] = path.getLength();
            key[k++] = path.getX(0);
            key[k++] = path.getY(0);
            key[k++] = path.getZ(0);
            key[k++] = path.getX(last);
            key[k++] = path.getY(last);
            key[k++] = path.getZ(last);
        }

        if (this.world == world && Arrays.equals(key, this.key)) return this.doors;

        this.key = key;
        this.world = world;
        this.doors = new ArrayList<>();

        for (Marker marker : markers) this.doors.add(create(world, ground, marker, paths, x, z));

        if (width >= 0D) this.search(world, ground, paths, width + 3.5D);

        return this.doors;
    }

    private static Door create(World world, Ground ground, Marker marker, List<CrowdPath> paths, double x, double z)
    {
        BlockPos center = BlockPos.ofFloored(marker.x(), marker.y() + 0.1D, marker.z());
        BlockPos found = null;
        double best = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(center.add(-SNAP, -1, -SNAP), center.add(SNAP, 1, SNAP)))
        {
            if (!isDoor(world.getBlockState(pos))) continue;

            double distance = pos.toImmutable().toCenterPos().squaredDistanceTo(marker.x(), marker.y() + 0.5D, marker.z());

            if (distance < best)
            {
                best = distance;
                found = pos.toImmutable();
            }
        }

        double[] from = getClosest(paths, marker.x(), marker.z(), x, z);

        if (found != null) return create(world, ground, found, from, marker.opens());

        double dx = marker.x() - from[0];
        double dz = marker.z() - from[1];
        double distance = Math.hypot(dx, dz);

        if (distance < 0.05D)
        {
            dx = distance = 1D;
            dz = 0D;
        }

        return finish(ground, marker.x(), marker.y(), marker.z(), dx / distance, dz / distance, false);
    }

    private static Door create(World world, Ground ground, BlockPos pos, double[] from, boolean opens)
    {
        BlockState state = world.getBlockState(pos);
        Direction facing = state.get(Properties.HORIZONTAL_FACING);
        BlockPos other = getOther(world, pos, state);
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;

        if (other != null)
        {
            /* Right through the middle of both */
            x = (x + other.getX() + 0.5D) / 2D;
            z = (z + other.getZ() + 0.5D) / 2D;
        }

        double dirX = facing.getOffsetX();
        double dirZ = facing.getOffsetZ();

        if ((x - from[0]) * dirX + (z - from[1]) * dirZ < 0D)
        {
            dirX = -dirX;
            dirZ = -dirZ;
        }

        return finish(ground, x, pos.getY(), z, dirX, dirZ, opens);
    }

    /** As far in as there is room. */
    private static Door finish(Ground ground, double x, double y, double z, double dirX, double dirZ, boolean opens)
    {
        double depth = 0.35D;

        for (double way = 1.8D; way > 0.6D; way -= 0.3D)
        {
            double floor = ground.find(x + dirX * way, y, z + dirZ * way);

            if (!Double.isNaN(floor) && Math.abs(floor - y) < 1.1D)
            {
                depth = way;

                break;
            }
        }

        return new Door(x, y, z, dirX, dirZ, depth, opens);
    }

    private static double[] getClosest(List<CrowdPath> paths, double x, double z, double otherX, double otherZ)
    {
        double[] sample = new double[5];
        double[] found = {otherX, otherZ};
        double best = Double.MAX_VALUE;

        for (CrowdPath path : paths)
        {
            path.sample(path.project(x, z), sample);

            double distance = Math.hypot(sample[0] - x, sample[2] - z);

            if (distance < best)
            {
                best = distance;
                found = new double[] {sample[0], sample[2]};
            }
        }

        return found;
    }

    /** All the ones along the routes. */
    private void search(World world, Ground ground, List<CrowdPath> paths, double reach)
    {
        for (CrowdPath path : paths)
        {
            double[] sample = new double[5];

            for (double at = 0D; at <= path.getLength() && this.doors.size() < MOST; at += 2D)
            {
                path.sample(at, sample);

                BlockPos low = BlockPos.ofFloored(sample[0] - reach, sample[1] - 1D, sample[2] - reach);
                BlockPos high = BlockPos.ofFloored(sample[0] + reach, sample[1] + 1.5D, sample[2] + reach);

                for (BlockPos pos : BlockPos.iterate(low, high))
                {
                    if (this.doors.size() >= MOST) break;
                    if (!isDoor(world.getBlockState(pos))) continue;

                    double x = pos.getX() + 0.5D;
                    double z = pos.getZ() + 0.5D;
                    double[] from = getClosest(paths, x, z, x, z);

                    if (Math.hypot(from[0] - x, from[1] - z) > reach || this.isKnown(x, pos.getY(), z)) continue;

                    this.doors.add(create(world, ground, pos.toImmutable(), from, true));
                }
            }
        }
    }

    private boolean isKnown(double x, double y, double z)
    {
        for (Door door : this.doors)
        {
            if (Math.hypot(door.x() - x, door.z() - z) < 0.9D && Math.abs(door.y() - y) < 1D) return true;
        }

        return false;
    }

    private static boolean isDoor(BlockState state)
    {
        if (state.getBlock() instanceof DoorBlock) return state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;

        return state.getBlock() instanceof FenceGateBlock;
    }

    /** The other half of a double door. */
    private static BlockPos getOther(World world, BlockPos pos, BlockState state)
    {
        Direction facing = state.get(Properties.HORIZONTAL_FACING);

        for (Direction side : new Direction[] {facing.rotateYClockwise(), facing.rotateYCounterclockwise()})
        {
            BlockState other = world.getBlockState(pos.offset(side));

            if (other.getBlock() != state.getBlock() || other.get(Properties.HORIZONTAL_FACING) != facing) continue;
            if (state.getBlock() instanceof DoorBlock && (other.get(DoorBlock.HALF) != state.get(DoorBlock.HALF) || other.get(DoorBlock.HINGE) == state.get(DoorBlock.HINGE))) continue;

            return pos.offset(side);
        }

        return null;
    }

    /* On screen */

    /** Told for every frame, which is how long they stay open. */
    public static void show(World world, List<Door> doors, IntPredicate open)
    {
        for (int i = 0; i < doors.size(); i++)
        {
            Door door = doors.get(i);

            if (!door.opens() || !open.test(i)) continue;

            BlockPos pos = BlockPos.ofFloored(door.x() - Math.abs(door.dirZ()) * 0.01D, door.y() + 0.1D, door.z() - Math.abs(door.dirX()) * 0.01D);
            BlockState state = world.getBlockState(pos);

            if (!isDoor(state)) continue;

            BlockPos other = getOther(world, pos, state);

            hold(world, pos);

            if (other != null) hold(world, other);
        }
    }

    private static void hold(World world, BlockPos pos)
    {
        BlockState state = world.getBlockState(pos);

        set(world, pos.toImmutable(), state);

        if (state.getBlock() instanceof DoorBlock) set(world, pos.up().toImmutable(), world.getBlockState(pos.up()));
    }

    private static void set(World world, BlockPos pos, BlockState state)
    {
        Held held = OPEN.get(pos);

        if (held != null && held.world == world && held.after == state)
        {
            held.last = clock;

            return;
        }

        if (!state.contains(Properties.OPEN) || state.get(Properties.OPEN)) return;

        held = new Held(world, state, state.with(Properties.OPEN, true));
        held.last = clock;
        OPEN.put(pos, held);
        put(world, pos, held.after);
    }

    private static void put(World world, BlockPos pos, BlockState state)
    {
        /* Seen at once, and nobody next to it has to know */
        world.setBlockState(pos, state, Block.NOTIFY_LISTENERS | Block.REDRAW_ON_MAIN_THREAD | Block.FORCE_STATE);
    }

    /** What is there when nobody is walking through: what is only open on screen doesn't count for anyone. */
    public static BlockState getReal(World world, BlockPos pos, BlockState state)
    {
        if (OPEN.isEmpty()) return state;

        Held held = OPEN.get(pos);

        return held != null && held.world == world && held.after == state ? held.before : state;
    }

    /** Close everything that has been let go of. */
    public static void tick()
    {
        clock += 1;

        for (Iterator<Map.Entry<BlockPos, Held>> it = OPEN.entrySet().iterator(); it.hasNext();)
        {
            Map.Entry<BlockPos, Held> entry = it.next();
            Held held = entry.getValue();

            if (clock - held.last <= PATIENCE) continue;

            close(entry.getKey(), held);
            it.remove();
        }
    }

    private static void close(BlockPos pos, Held held)
    {
        /* Unless somebody else has changed it in the meantime */
        if (held.world.getBlockState(pos) == held.after) put(held.world, pos, held.before);
    }

    /** Close those of this crowd that nobody walks through any more, without waiting. */
    public static void hide(World world, List<Door> doors, IntPredicate open)
    {
        if (OPEN.isEmpty()) return;

        for (int i = 0; i < doors.size(); i++)
        {
            Door door = doors.get(i);

            if (open.test(i)) continue;

            for (Iterator<Map.Entry<BlockPos, Held>> it = OPEN.entrySet().iterator(); it.hasNext();)
            {
                Map.Entry<BlockPos, Held> entry = it.next();
                BlockPos pos = entry.getKey();

                /* Another crowd may still want it */
                if (entry.getValue().world != world || entry.getValue().last >= clock || Math.hypot(pos.getX() + 0.5D - door.x(), pos.getZ() + 0.5D - door.z()) > 0.6D || Math.abs(pos.getY() + 0.5D - door.y() - 1D) > 1.1D) continue;

                close(pos, entry.getValue());
                it.remove();
            }
        }
    }
}
