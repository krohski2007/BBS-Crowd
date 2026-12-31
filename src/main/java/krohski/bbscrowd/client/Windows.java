package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import net.minecraft.block.AbstractGlassBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalConnectingBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Lights up the windows of the houses around at night. Nothing in the world is changed for it. */
public class Windows
{
    private static final int REACH = 44;
    private static final int HEIGHT = 20;
    /** How many blocks are looked at in one frame */
    private static final int STEP = 9000;
    private static final int[] COLORS = {0xffc46b, 0xffd48a, 0xffb457, 0xffe2ae, 0xcfe4ff};

    /** @param axis which way it can be looked through: 0 for along X, 1 for along Z, 2 for both */
    private record Pane(int x, int y, int z, int axis, boolean thin, int color, float strength)
    {}

    private List<Pane> panes = List.of();
    private List<Pane> found = new ArrayList<>();
    private BlockPos center;
    private int at;
    private World world;

    /** Look around a bit further; it goes around again and again, as somebody may be building there. */
    private void search(World world, BlockPos middle)
    {
        if (this.world != world || this.center == null || this.center.getManhattanDistance(middle) > 24)
        {
            this.world = world;
            this.center = middle;
            this.at = 0;
            this.found = new ArrayList<>();
        }

        int size = REACH * 2 + 1;
        int total = size * size * HEIGHT;
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int i = 0; i < STEP; i++)
        {
            if (this.at >= total)
            {
                this.panes = this.found;
                this.found = new ArrayList<>();
                this.at = 0;

                return;
            }

            int x = this.center.getX() - REACH + this.at % size;
            int z = this.center.getZ() - REACH + this.at / size % size;
            int y = this.center.getY() - 3 + this.at / (size * size);

            this.at += 1;

            BlockState state = world.getBlockState(pos.set(x, y, z));
            boolean thin = state.getBlock() instanceof PaneBlock;

            if (!thin && !(state.getBlock() instanceof AbstractGlassBlock)) continue;

            boolean alongX;
            boolean alongZ;

            if (thin)
            {
                /* Where it connects to is where it doesn't look */
                alongZ = state.contains(HorizontalConnectingBlock.EAST) && (state.get(HorizontalConnectingBlock.EAST) || state.get(HorizontalConnectingBlock.WEST));
                alongX = state.contains(HorizontalConnectingBlock.NORTH) && (state.get(HorizontalConnectingBlock.NORTH) || state.get(HorizontalConnectingBlock.SOUTH));
            }
            else
            {
                alongX = this.isOpen(world, x + 1, y, z) || this.isOpen(world, x - 1, y, z);
                alongZ = this.isOpen(world, x, y, z + 1) || this.isOpen(world, x, y, z - 1);
            }

            if (!alongX && !alongZ) continue;

            /* The same light for a whole window, and somebody is asleep already behind some of them */
            long look = CrowdAgent.mix(Math.floorDiv(x, 3) * 73856093L ^ Math.floorDiv(y, 4) * 83492791L ^ Math.floorDiv(z, 3) * 19349663L);

            if ((look >>> 8 & 255) / 255F > 0.66F) continue;

            this.found.add(new Pane(x, y, z, alongX && alongZ ? 2 : alongX ? 0 : 1, thin, COLORS[(int) Math.floorMod(look >> 20, (long) COLORS.length)], 0.62F + (look >>> 30 & 255) / 255F * 0.3F));
        }
    }

    private boolean isOpen(World world, int x, int y, int z)
    {
        return world.getBlockState(new BlockPos(x, y, z)).isAir();
    }

    public void render(StageFrame frame, double x, double y, double z)
    {
        if (frame.world == null || frame.shadowPass || frame.picking) return;

        this.search(frame.world, BlockPos.ofFloored(x, y, z));

        if (this.panes.isEmpty()) return;

        MatrixStack stack = frame.stack;
        BufferBuilder builder = CrowdGuides.begin();
        boolean any = false;

        for (Pane pane : this.panes)
        {
            frame.push(pane.x() + 0.5D, pane.y(), pane.z() + 0.5D);

            if (frame.isVisible(1.5F))
            {
                any = true;

                float depth = pane.thin() ? 0.075F : 0.508F;

                if (pane.axis() != 1) CrowdGuides.box(builder, stack, -depth, 0F, -0.5F, depth, 1F, 0.5F, pane.color(), pane.strength());
                if (pane.axis() != 0) CrowdGuides.box(builder, stack, -0.5F, 0F, -depth, 0.5F, 1F, depth, pane.color(), pane.strength());
            }

            stack.pop();
        }

        if (any) CrowdGuides.end(builder, true);
        else
        {
            BufferBuilder.BuiltBuffer buffer = builder.endNullable();

            if (buffer != null) buffer.release();
        }
    }
}
