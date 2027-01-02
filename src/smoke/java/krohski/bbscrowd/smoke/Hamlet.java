package krohski.bbscrowd.smoke;

import java.util.Random;
import java.util.function.Consumer;

/** A village from long ago, next to the town: a street along Z, a tavern, and fields around it. */
public class Hamlet
{
    /** The middle of the street */
    public static final int X = -98;
    public static final int Z = 20;
    /** The middle of the tavern */
    public static final int TAVERN = X + 36;

    private static final int GROUND = Town.GROUND;

    private final Consumer<String> command;
    private final Random random = new Random(3L);

    public Hamlet(Consumer<String> command)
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

        this.fill(X - 7, floor, Z - 34, X + 7, floor, Z + 34, "coarse_dirt");
        this.fill(X - 5, floor, Z - 34, X + 5, floor, Z + 34, "dirt_path");

        for (int i = 0; i < 260; i++)
        {
            this.set(X + this.random.nextInt(13) - 6, floor, Z - 34 + this.random.nextInt(69), new String[] {"cobblestone", "gravel", "coarse_dirt", "mossy_cobblestone"}[this.random.nextInt(4)]);
        }

        for (int i = -3; i <= 2; i++)
        {
            this.house(X - 9, Z + i * 11, -1, i);
            this.house(X + 9, Z + i * 11 + 2, 1, i + 1);
        }

        this.tavern();

        for (int i = 0; i < 90; i++)
        {
            int x = (this.random.nextBoolean() ? 1 : -1) * (20 + this.random.nextInt(14));

            if (x < 20) this.set(X + x, GROUND, Z - 34 + this.random.nextInt(69), new String[] {"grass", "poppy", "fern", "oxeye_daisy", "dandelion"}[this.random.nextInt(5)]);
        }
    }

    /** Beams with white in between, and a steep roof. The front is at x. */
    private void house(int x, int z, int out, int kind)
    {
        int back = x + out * 7;
        int x1 = Math.min(x, back), x2 = Math.max(x, back);
        String beam = kind % 2 == 0 ? "dark_oak_log" : "spruce_log";
        String roof = new String[] {"dark_oak", "spruce", "brick"}[Math.floorMod(kind, 3)];

        this.fill(x1, GROUND, z, x2, GROUND + 1, z + 8, "cobblestone");
        this.fill(x1, GROUND + 2, z, x2, GROUND + 6, z + 8, "white_terracotta");
        this.fill(x1 + 1, GROUND, z + 1, x2 - 1, GROUND + 6, z + 7, "air");

        for (int at : new int[] {z, z + 4, z + 8})
        {
            this.fill(x, GROUND, at, x, GROUND + 6, at, beam);
            this.fill(back, GROUND, at, back, GROUND + 6, at, beam);
        }

        this.fill(x, GROUND + 3, z, x, GROUND + 3, z + 8, beam + "[axis=z]");
        this.fill(x, GROUND + 6, z, x, GROUND + 6, z + 8, beam + "[axis=z]");

        for (int at : new int[] {z + 2, z + 6})
        {
            this.set(x, GROUND + 5, at, "yellow_stained_glass_pane[north=true,south=true]");
            this.set(x - out, GROUND + 4, at, "spruce_trapdoor[open=false,half=top,facing=" + (out > 0 ? "west" : "east") + "]");
        }

        this.set(x, GROUND + 1, z + 6, "yellow_stained_glass_pane[north=true,south=true]");

        String facing = out > 0 ? "east" : "west";

        this.fill(x, GROUND, z + 2, x, GROUND + 1, z + 2, "air");
        this.set(x, GROUND, z + 2, "spruce_door[half=lower,facing=" + facing + "]");
        this.set(x, GROUND + 1, z + 2, "spruce_door[half=upper,facing=" + facing + "]");
        this.set(x - out, GROUND + 2, z + 4, "lantern");
        this.set(x - out, GROUND + 3, z + 4, "spruce_fence");

        /* The ridge goes along the street */
        for (int i = 0; i < 5; i++)
        {
            int a = x1 - 1 + i, b = x2 + 1 - i;

            this.fill(a, GROUND + 6 + i, z - 1, a, GROUND + 6 + i, z + 9, roof + "_stairs[facing=east]");
            this.fill(b, GROUND + 6 + i, z - 1, b, GROUND + 6 + i, z + 9, roof + "_stairs[facing=west]");

            if (i > 0)
            {
                this.fill(a + 1, GROUND + 6 + i, z, b - 1, GROUND + 6 + i, z, "white_terracotta");
                this.fill(a + 1, GROUND + 6 + i, z + 8, b - 1, GROUND + 6 + i, z + 8, "white_terracotta");
            }
        }
    }

    private void tavern()
    {
        int x1 = TAVERN - 8, x2 = TAVERN + 8, z1 = Z - 8, z2 = Z + 8;

        this.fill(x1, GROUND - 1, z1, x2, GROUND + 5, z2, "stripped_spruce_log");
        this.fill(x1 + 1, GROUND, z1 + 1, x2 - 1, GROUND + 4, z2 - 1, "air");
        this.fill(x1 + 1, GROUND - 1, z1 + 1, x2 - 1, GROUND - 1, z2 - 1, "spruce_planks");
        this.fill(x1, GROUND, z1, x2, GROUND + 1, z1, "cobblestone");
        this.fill(x1, GROUND, z2, x2, GROUND + 1, z2, "cobblestone");
        this.fill(x1, GROUND, z1, x1, GROUND + 1, z2, "cobblestone");
        this.fill(x2, GROUND, z1, x2, GROUND + 1, z2, "cobblestone");

        for (int x = x1 + 2; x < x2; x += 4)
        {
            this.fill(x, GROUND + 4, z1 + 1, x, GROUND + 4, z2 - 1, "dark_oak_log[axis=z]");

            for (int z = z1 + 3; z < z2; z += 5) this.set(x, GROUND + 3, z, "lantern[hanging=true]");
        }

        for (int z = z1 + 2; z < z2; z += 4)
        {
            this.fill(x1, GROUND + 2, z, x1, GROUND + 3, z, "yellow_stained_glass_pane[north=true,south=true]");
            this.fill(x2, GROUND + 2, z, x2, GROUND + 3, z, "yellow_stained_glass_pane[north=true,south=true]");
        }

        /* A fire, and barrels in the corners */
        this.fill(x2 - 2, GROUND, Z - 2, x2 - 1, GROUND + 4, Z + 2, "bricks");
        this.fill(x2 - 2, GROUND, Z - 1, x2 - 2, GROUND + 1, Z + 1, "air");
        this.set(x2 - 1, GROUND, Z, "netherrack");
        this.fill(x2 - 2, GROUND, Z - 1, x2 - 2, GROUND, Z + 1, "campfire");
        this.fill(x1 + 1, GROUND, z1 + 1, x1 + 2, GROUND, z1 + 2, "barrel[facing=up]");
        this.set(x1 + 1, GROUND + 1, z1 + 1, "barrel[facing=up]");
        this.fill(x1 + 1, GROUND, z2 - 1, x1 + 3, GROUND + 1, z2 - 1, "barrel[facing=south]");
        this.fill(x2 - 3, GROUND, z2 - 1, x2 - 1, GROUND + 1, z2 - 1, "bookshelf");
        this.fill(TAVERN, GROUND, z1, TAVERN, GROUND + 1, z1, "air");
    }
}
