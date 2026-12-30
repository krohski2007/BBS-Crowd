package krohski.bbscrowd.client;

import java.awt.image.BufferedImage;
import java.util.Random;

/** Paints skins of ordinary people, so there is a crowd to look at before anyone looks for skins. */
public class CrowdSkinPainter
{
    private static final int[] SKINS = {0xf6d3b3, 0xf0c8a0, 0xe6b58a, 0xd79f70, 0xc98f62, 0xa8714a, 0x8a5a3a, 0x6f4429};
    private static final int[] HAIRS = {0x1f1a18, 0x2b2019, 0x3a2a1c, 0x5b3a1e, 0x8a5a2c, 0xb5502b, 0xd9b04e, 0xb9b4ac, 0x6b2f22};
    private static final int[] TOPS = {0x8c2f2a, 0x3b4a7a, 0x10c9a4, 0x3fa27a, 0xb04a8a, 0xc98a2a, 0x5a6470, 0xe9e4da, 0x8fb8dc, 0x2f3338, 0x6d4aa8, 0xd8d0c0, 0x47704a, 0xd06a4a};
    private static final int[] LEGS = {0x3f5f8f, 0x2b3150, 0x39404a, 0x5a3a24, 0x2a3438, 0x6b5a4a, 0x7d8894, 0x24262b, 0x8a7a5c};
    private static final int[] SHOES = {0x3a2c22, 0x17191c, 0xe8e4dc, 0x4a3322, 0x7a2f2a};

    private final BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
    private final Random random;
    private final int arm;

    private CrowdSkinPainter(long seed, boolean slim)
    {
        this.random = new Random(seed * 0x9E3779B97F4A7C15L ^ (slim ? 0x51L : 0x77L));
        this.arm = slim ? 3 : 4;
    }

    public static BufferedImage paint(long seed, boolean slim)
    {
        CrowdSkinPainter painter = new CrowdSkinPainter(seed, slim);

        painter.paint();

        return painter.image;
    }

    private int pick(int[] colors)
    {
        return vary(colors[this.random.nextInt(colors.length)], 1D + (this.random.nextDouble() - 0.5D) * 0.16D);
    }

    private static int vary(int color, double light)
    {
        int r = (int) Math.max(0D, Math.min(255D, (color >> 16 & 255) * light));
        int g = (int) Math.max(0D, Math.min(255D, (color >> 8 & 255) * light));
        int b = (int) Math.max(0D, Math.min(255D, (color & 255) * light));

        return r << 16 | g << 8 | b;
    }

    private void dot(int x, int y, int color)
    {
        this.image.setRGB(x, y, 0xff000000 | color);
    }

    private void box(int x, int y, int w, int h, int color, double light)
    {
        for (int i = x; i < x + w; i++)
        {
            for (int j = y; j < y + h; j++)
            {
                /* Lighter at the top and a bit uneven, like skins made by hand */
                double k = light * (1.06D - 0.16D * (j - y) / Math.max(1, h - 1)) * (0.955D + this.random.nextDouble() * 0.09D);

                this.dot(i, j, vary(color, k));
            }
        }
    }

    private void box(int x, int y, int w, int h, int color)
    {
        this.box(x, y, w, h, color, 1D);
    }

    /** The rows from top to bottom of a limb or a body, all around. */
    private void part(int x, int y, int w, int h, int d, int color, int top, int bottom)
    {
        if (top == 0) this.box(x + d, y, w, d, color, 1.08D);
        if (bottom == h) this.box(x + d + w, y, w, d, color, 0.75D);

        this.box(x, y + d + top, d, bottom - top, color, 0.9D);
        this.box(x + d, y + d + top, w, bottom - top, color, 1D);
        this.box(x + d + w, y + d + top, d, bottom - top, color, 0.9D);
        this.box(x + d * 2 + w, y + d + top, w, bottom - top, color, 0.95D);
    }

    private void paint()
    {
        int skin = this.pick(SKINS);
        int hair = this.pick(HAIRS);
        int top = this.pick(TOPS);
        int legs = this.pick(LEGS);
        int shoes = this.pick(SHOES);
        int style = this.random.nextInt(4);
        int sleeves = this.random.nextInt(4) == 0 ? this.pick(TOPS) : top;
        int sleeve = this.random.nextInt(3) == 0 ? 4 : 9;

        this.paintHead(skin, hair, style);
        this.part(16, 16, 8, 12, 4, top, 0, 12);
        this.box(16, 30, 24, 2, vary(legs, 0.6D));

        for (int[] at : new int[][] {{40, 16}, {32, 48}})
        {
            this.part(at[0], at[1], this.arm, 12, 4, sleeves, 0, sleeve);
            this.part(at[0], at[1], this.arm, 12, 4, skin, sleeve, 12);
        }

        for (int[] at : new int[][] {{0, 16}, {16, 48}})
        {
            this.part(at[0], at[1], 4, 12, 4, legs, 0, 9);
            this.part(at[0], at[1], 4, 12, 4, shoes, 9, 12);
        }

        this.paintClothes(top, legs, skin);
        this.paintExtras(hair, style);
    }

    /** @param style 0 short, 1 long, 2 bald or shaved, 3 a fringe */
    private void paintHead(int skin, int hair, int style)
    {
        this.part(0, 0, 8, 8, 8, skin, 0, 8);

        if (style != 2 || this.random.nextInt(3) != 0)
        {
            double light = style == 2 ? 0.8D : 1D;
            int front = style == 3 ? 3 : style == 2 ? 1 : 2;

            this.box(8, 0, 8, 8, hair, light);
            this.box(0, 8, 8, style == 2 ? 3 : 5, hair, 0.95D * light);
            this.box(8, 8, 8, front, hair, light);
            this.box(16, 8, 8, style == 2 ? 3 : 5, hair, 0.95D * light);
            this.box(24, 8, 8, style == 1 ? 8 : style == 2 ? 4 : 6, hair, 0.95D * light);
            this.box(5, 11, 3, 2, skin, 0.95D);
            this.box(16, 11, 3, 2, skin, 0.95D);

            if (style == 3)
            {
                this.box(11 + this.random.nextInt(3), 10, 2, 1, skin);
            }
        }

        int[] eyes = {0x34283c, 0x3a5a7a, 0x3f6a45, 0x5a3a22, 0x24262b};
        int eye = eyes[this.random.nextInt(eyes.length)];

        for (int x : new int[] {9, 14}) this.dot(x, 12, 0xf5f5f5);
        for (int x : new int[] {10, 13}) this.dot(x, 12, eye);
        for (int x : new int[] {9, 10, 13, 14}) this.dot(x, 11, vary(hair, 0.8D));

        this.dot(11, 13, vary(skin, 0.84D));
        this.dot(12, 13, vary(skin, 0.84D));
        this.dot(11, 14, vary(skin, 0.7D));
        this.dot(12, 14, vary(skin, 0.7D));

        if (style != 1 && this.random.nextInt(4) == 0)
        {
            /* A beard */
            this.box(8, 13, 8, 3, hair, 0.95D);
            this.box(7, 12, 1, 3, hair, 0.9D);
            this.box(16, 12, 1, 3, hair, 0.9D);
            this.box(11, 14, 2, 1, vary(skin, 0.72D));
        }
    }

    private void paintClothes(int top, int legs, int skin)
    {
        int second = this.pick(TOPS);

        switch (this.random.nextInt(8))
        {
            case 0 ->
            {
                /* An open jacket */
                this.box(22, 20, 4, 11, second);
                this.box(20, 36, 2, 11, top, 0.92D);
                this.box(26, 36, 2, 11, top, 0.92D);
                this.box(16, 36, 4, 11, top, 0.88D);
                this.box(28, 36, 12, 11, top, 0.9D);
            }
            case 1 ->
            {
                /* An apron */
                int cloth = this.random.nextBoolean() ? 0xf1ece2 : 0x5a4030;

                this.box(21, 38, 6, 10, cloth);
                this.box(4, 36, 4, 6, cloth);
                this.box(4, 52, 4, 6, cloth);
            }
            case 2 ->
            {
                /* A dress or a long coat */
                for (int[] at : new int[][] {{0, 32}, {0, 48}}) this.part(at[0], at[1], 4, 12, 4, top, 0, 7);

                this.box(16, 28, 24, 2, vary(second, 1.1D));
            }
            case 3 ->
            {
                /* Stripes */
                for (int y = 21; y < 30; y += 3) this.box(16, y, 24, 1, second);
            }
            case 4 ->
            {
                /* Overalls */
                this.box(20, 25, 8, 7, legs);
                this.box(20, 20, 1, 5, legs);
                this.box(27, 20, 1, 5, legs);
                this.box(32, 24, 8, 8, legs, 0.95D);
            }
            case 5 ->
            {
                /* A shirt with a tie */
                this.box(20, 20, 8, 1, 0xe9e4da);
                this.box(23, 21, 2, 7, second, 0.9D);
            }
            case 6 ->
            {
                /* A hoodie: a hood on the back, a pocket and strings */
                this.box(32, 36, 8, 4, top, 0.85D);
                this.box(21, 42, 6, 4, top, 0.85D);
                this.dot(22, 22, 0xeeeeee);
                this.dot(25, 22, 0xeeeeee);
                this.dot(22, 23, 0xeeeeee);
                this.dot(25, 23, 0xeeeeee);
            }
            default ->
            {
                /* A plain top with a neckline */
                this.box(22, 20, 4, 1, skin);
                this.box(23, 21, 2, 1, skin);
            }
        }

        if (this.random.nextInt(6) == 0)
        {
            /* A backpack strap */
            int strap = 0x4a3a2a;

            for (int i = 0; i < 10; i++) this.dot(20 + i * 7 / 9, 20 + i, strap);
            for (int i = 0; i < 10; i++) this.dot(39 - i * 7 / 9, 20 + i, strap);
        }
    }

    private void paintExtras(int hair, int style)
    {
        if (style == 1)
        {
            /* Long hair sits a bit above the head and falls onto the back */
            this.box(40, 0, 8, 8, hair, 1.05D);
            this.box(56, 8, 8, 8, hair);
            this.box(32, 8, 5, 8, hair, 0.9D);
            this.box(51, 8, 5, 8, hair, 0.9D);
            this.box(40, 8, 8, 2, hair);
            this.box(32, 36, 8, 4, hair, 0.9D);
        }

        switch (this.random.nextInt(style == 1 ? 9 : 6))
        {
            case 0 ->
            {
                /* A cap */
                int cap = this.pick(TOPS);

                this.box(40, 0, 8, 8, cap, 1.05D);
                for (int x = 32; x < 64; x += 8) this.box(x, 8, 8, 2, cap);
                this.box(40, 10, 8, 1, cap, 0.7D);
            }
            case 1 ->
            {
                /* A beanie */
                int wool = this.pick(TOPS);

                this.box(40, 0, 8, 8, wool);
                for (int x = 32; x < 64; x += 8)
                {
                    this.box(x, 8, 8, 2, wool, 0.95D);
                    this.box(x, 10, 8, 1, wool, 1.2D);
                }
            }
            case 2 ->
            {
                /* Glasses */
                int frame = 0x202226;

                for (int x : new int[] {41, 42, 45, 46})
                {
                    this.dot(x, 11, frame);
                    this.dot(x, 13, frame);
                }

                for (int x : new int[] {40, 43, 44, 47}) this.dot(x, 12, frame);
            }
            default -> {}
        }
    }
}
