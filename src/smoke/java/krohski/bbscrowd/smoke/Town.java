package krohski.bbscrowd.smoke;

import java.util.Random;
import java.util.function.Consumer;

/**
 * A small town on a flat world: a street along the X axis with a square to the south of it.
 * Everything stands on {@link #GROUND}.
 */
public class Town
{
    public static final int GROUND = -60;

    private static final String[] WALLS = {"white_terracotta", "bricks", "smooth_sandstone", "mud_bricks", "light_gray_terracotta", "yellow_terracotta", "stone_bricks", "cyan_terracotta"};
    private static final String[] ROOFS = {"dark_oak", "brick", "deepslate_tile", "spruce", "dark_prismarine", "red_nether_brick"};
    private static final String[] AWNINGS = {"red", "cyan", "orange", "lime", "blue", "magenta"};
    private static final String[] GOODS = {"barrel", "hay_block", "pumpkin", "melon", "composter", "potted_azalea_bush", "potted_red_tulip", "crafting_table"};

    private final Consumer<String> command;
    private final Random random = new Random(7L);
    private int house;

    public Town(Consumer<String> command)
    {
        this.command = command;
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block)
    {
        this.command.accept("fill " + x1 + " " + y1 + " " + z1 + " " + x2 + " " + y2 + " " + z2 + " minecraft:" + block);
    }

    private void set(int x, int y, int z, String block)
    {
        this.command.accept("setblock " + x + " " + y + " " + z + " minecraft:" + block);
    }

    public void build()
    {
        int floor = GROUND - 1;

        this.fill(-48, floor, -7, 48, floor, 7, "polished_andesite");
        this.fill(-48, floor, -3, 48, floor, 3, "stone_bricks");
        this.fill(-12, floor, 4, 12, floor, 24, "polished_andesite");
        this.fill(-10, floor, 6, 10, floor, 20, "stone_bricks");

        for (int i = 0; i < 170; i++)
        {
            String block = new String[] {"cracked_stone_bricks", "mossy_stone_bricks", "cobblestone", "andesite"}[this.random.nextInt(4)];

            this.set(this.random.nextInt(97) - 48, floor, this.random.nextInt(7) - 3, block);
        }

        for (int i = 0; i < 50; i++)
        {
            this.set(this.random.nextInt(21) - 10, floor, this.random.nextInt(15) + 6, i % 2 == 0 ? "cracked_stone_bricks" : "mossy_stone_bricks");
        }

        this.row(-40, 40, -7, -1);
        this.row(-40, -13, 7, 1);
        this.row(13, 40, 7, 1);
        this.row(-12, 12, 23, 1);
        this.gate(41, 48);
        this.gate(-48, -41);

        for (int x = -36; x <= 36; x += 9)
        {
            this.lamp(x, -4);
            this.lamp(x + 4, 4);
        }

        /* The square */
        this.fill(-2, GROUND, 14, 2, GROUND, 18, "spruce_planks");
        this.fill(-2, GROUND, 14, 2, GROUND, 14, "stripped_spruce_log[axis=x]");
        this.fill(-2, GROUND, 18, 2, GROUND, 18, "stripped_spruce_log[axis=x]");

        for (int x : new int[] {-2, 2})
        {
            this.fill(x, GROUND + 1, 18, x, GROUND + 3, 18, "spruce_fence");
            this.set(x, GROUND + 4, 18, "lantern");
        }

        for (int x : new int[] {-10, 10})
        {
            this.tree(x, 20);
        }

        this.hospital();
        this.stall(-11, 12, "red");
        this.stall(11, 12, "cyan");
    }

    /** The middle of the hallway of the hospital, which bends a little. */
    public static double getHall(double x)
    {
        return -46D + Math.sin(x / 8D) * 4D;
    }

    private void hospital()
    {
        this.fill(-26, GROUND - 1, -58, 26, GROUND + 5, -34, "white_concrete");

        for (int x = -24; x <= 24; x++)
        {
            int z = (int) Math.round(getHall(x) - 0.5D);

            this.fill(x, GROUND, z - 2, x, GROUND + 3, z + 3, "air");
            this.fill(x, GROUND - 1, z - 2, x, GROUND - 1, z + 3, "light_gray_concrete");
            this.fill(x, GROUND - 1, z, x, GROUND - 1, z + 1, "white_concrete");
            this.fill(x, GROUND + 4, z, x, GROUND + 4, z + 1, Math.floorMod(x, 4) < 3 ? "sea_lantern" : "smooth_quartz");
            this.fill(x, GROUND + 1, z - 3, x, GROUND + 1, z - 3, "cyan_concrete");
            this.fill(x, GROUND + 1, z + 4, x, GROUND + 1, z + 4, "cyan_concrete");

            if (Math.floorMod(x, 7) == 3)
            {
                /* Doors */
                for (int side : new int[] {z - 3, z + 4})
                {
                    String facing = side < z ? "north" : "south";
                    int in = side < z ? -1 : 1;

                    this.fill(x - 1, GROUND, side + in, x + 1, GROUND + 2, side + in * 3, "air");
                    this.set(x + 1, GROUND + 3, side + in * 2, "sea_lantern");
                    this.set(x, GROUND, side, "birch_door[half=lower,facing=" + facing + "]");
                    this.set(x, GROUND + 1, side, "birch_door[half=upper,facing=" + facing + "]");
                    this.fill(x, GROUND + 2, side, x, GROUND + 2, side, "light_blue_stained_glass");
                }
            }
        }
    }

    private void row(int from, int to, int front, int inward)
    {
        int x = from;

        while (x <= to)
        {
            int width = 7 + this.random.nextInt(3);

            if (to - (x + width) < 6) width = to - x + 1;

            this.house(x, x + width - 1, front, inward, 2 + this.random.nextInt(2));
            x += width;
        }
    }

    /** @param inward  the way along Z from the street into the house */
    private void house(int x1, int x2, int front, int inward, int floors)
    {
        String wall = WALLS[this.house * 3 % WALLS.length];
        String roof = ROOFS[this.house * 5 % ROOFS.length];
        String out = inward > 0 ? "north" : "south";
        String in = inward > 0 ? "south" : "north";
        int top = GROUND + floors * 4 - 1;
        int back = front + 6 * inward;
        int door = (x1 + x2) / 2;
        int step = front - inward;

        this.fill(x1, GROUND, front, x2, top, back, wall + " hollow");

        for (int x : new int[] {x1, x2})
        {
            this.fill(x, GROUND, front, x, top, front, "dark_oak_log");
            this.fill(x, GROUND, back, x, top, back, "dark_oak_log");
        }

        for (int f = 1; f <= floors; f++)
        {
            this.fill(x1, GROUND + f * 4 - 1, front, x2, GROUND + f * 4 - 1, front, "stripped_dark_oak_log[axis=x]");
        }

        /* The shop downstairs */
        this.fill(x1 + 1, GROUND + 1, front, x2 - 1, GROUND + 2, front, "light_blue_stained_glass");
        this.fill(door - 1, GROUND, front, door + 1, GROUND + 2, front, wall);
        this.set(door, GROUND, front, "dark_oak_door[half=lower,facing=" + in + "]");
        this.set(door, GROUND + 1, front, "dark_oak_door[half=upper,facing=" + in + "]");

        for (int f = 1; f < floors; f++)
        {
            int y = GROUND + f * 4;

            for (int x = x1 + 2; x <= x2 - 2; x += 3)
            {
                this.fill(x, y + 1, front, x, y + 2, front, "light_blue_stained_glass");

                for (int side : new int[] {-1, 1})
                {
                    this.fill(x + side, y + 1, step, x + side, y + 2, step, "spruce_trapdoor[open=true,facing=" + out + "]");
                }

                if (this.random.nextInt(3) == 0) this.set(x, y, step, "flowering_azalea_leaves[persistent=true]");
            }
        }

        if (this.house % 4 != 3)
        {
            String color = AWNINGS[this.house % AWNINGS.length];

            for (int x = x1 + 1; x < x2; x++)
            {
                this.set(x, GROUND + 3, step, ((x & 1) == 0 ? color : "white") + "_wool");
            }
        }

        for (int x = x1 + 1; x < x2; x++)
        {
            if (Math.abs(x - door) > 1 && this.random.nextInt(5) < 2) this.set(x, GROUND, step, GOODS[this.random.nextInt(GOODS.length)]);
        }

        for (int i = 0; i < 4; i++)
        {
            if (i > 0) this.fill(x1, top + i, front + i * inward, x2, top + i, back - i * inward, wall);

            this.fill(x1, top + i, step + i * inward, x2, top + i, step + i * inward, roof + "_stairs[facing=" + in + "]");
            this.fill(x1, top + i, back + inward - i * inward, x2, top + i, back + inward - i * inward, roof + "_stairs[facing=" + out + "]");
        }

        this.fill(x1, top + 4, front + 3 * inward, x2, top + 4, front + 3 * inward, roof + "_slab");
        this.fill(x2 - 1, top + 2, front + 4 * inward, x2 - 1, top + 5, front + 4 * inward, "bricks");
        this.set(x2 - 1, top + 6, front + 4 * inward, "campfire[lit=true]");

        this.house += 1;
    }

    /** What closes the street off. */
    private void gate(int x1, int x2)
    {
        int top = GROUND + 13;

        this.fill(x1, GROUND, -7, x2, top - 4, 7, "stone_bricks");
        this.fill(x1, GROUND, -4, x2, top, 4, "stone_bricks");
        this.fill(x1, GROUND, -2, x2, GROUND + 4, 2, "air");
        this.fill(x1, GROUND + 5, -1, x2, GROUND + 5, 1, "air");

        for (int z = -4; z <= 4; z += 2)
        {
            this.fill(x1, top + 1, z, x1, top + 1, z, "stone_bricks");
            this.fill(x2, top + 1, z, x2, top + 1, z, "stone_bricks");
        }

        for (int z = -7; z <= 7; z += 2)
        {
            if (Math.abs(z) > 4)
            {
                this.set(x1, top - 3, z, "stone_bricks");
                this.set(x2, top - 3, z, "stone_bricks");
            }
        }

        for (int x : new int[] {x1, x2})
        {
            this.fill(x, GROUND + 8, -1, x, GROUND + 10, 1, "white_concrete");
            this.set(x, GROUND + 9, 0, "gold_block");
            this.set(x, GROUND + 7, -3, "cyan_wool");
            this.set(x, GROUND + 7, 3, "cyan_wool");
            this.fill(x, GROUND + 5, -3, x, GROUND + 6, -3, "cyan_wool");
            this.fill(x, GROUND + 5, 3, x, GROUND + 6, 3, "cyan_wool");
        }
    }

    private void lamp(int x, int z)
    {
        this.fill(x, GROUND, z, x, GROUND + 2, z, "dark_oak_fence");
        this.set(x, GROUND + 3, z, "lantern");
    }

    private void tree(int x, int z)
    {
        String leaves = "oak_leaves[persistent=true]";

        this.fill(x - 2, GROUND + 4, z - 2, x + 2, GROUND + 5, z + 2, leaves);
        this.fill(x - 1, GROUND + 6, z - 1, x + 1, GROUND + 6, z + 1, leaves);
        this.set(x, GROUND + 7, z, leaves);

        for (int corner : new int[] {-2, 2})
        {
            this.set(x + corner, GROUND + 5, z - 2, "air");
            this.set(x + corner, GROUND + 5, z + 2, "air");
        }

        this.fill(x, GROUND, z, x, GROUND + 5, z, "oak_log");
        this.set(x, GROUND - 1, z, "grass_block");
    }

    private void stall(int x, int z, String color)
    {
        for (int side : new int[] {-2, 2})
        {
            this.fill(x - 1, GROUND, z + side, x - 1, GROUND + 2, z + side, "spruce_fence");
            this.fill(x + 1, GROUND, z + side, x + 1, GROUND + 2, z + side, "spruce_fence");
        }

        for (int i = -2; i <= 2; i++)
        {
            this.fill(x - 1, GROUND + 3, z + i, x + 1, GROUND + 3, z + i, ((i & 1) == 0 ? color : "white") + "_wool");
        }

        this.fill(x, GROUND, z - 1, x, GROUND, z + 1, "barrel[facing=up]");
        this.set(x, GROUND + 1, z - 1, "potted_poppy");
        this.set(x, GROUND + 1, z + 1, "melon");
    }
}
