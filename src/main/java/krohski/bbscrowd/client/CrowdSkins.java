package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdAgent;
import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.resources.Link;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The skins people are dressed in: all pictures in one folder, no matter whether they were painted,
 * downloaded or put there by hand. Whether a skin is wide or slim is read off the picture itself.
 */
public class CrowdSkins
{
    public static final String FOLDER = "crowd_skins";

    private static final int PAINTED = 32;
    private static final long INTERVAL = 2000L;

    public record Skin(Link link, String name, boolean slim)
    {}

    private static final Map<String, Boolean> KNOWN = new HashMap<>();
    private static List<Skin> skins = Collections.emptyList();
    private static int revision;
    private static long stamp = Long.MIN_VALUE;
    private static long checked;

    public static File getFolder()
    {
        File folder = BBSMod.getAssetsPath(FOLDER);

        folder.mkdirs();

        return folder;
    }

    public static File getFolder(boolean slim)
    {
        File folder = new File(getFolder(), slim ? "slim" : "wide");

        folder.mkdirs();

        return folder;
    }

    /** Goes up whenever there are other skins than before. */
    public static int getRevision()
    {
        getSkins();

        return revision;
    }

    public static List<Skin> getSkins()
    {
        long now = System.currentTimeMillis();

        if (now - checked > INTERVAL)
        {
            checked = now;
            update();
        }

        return skins;
    }

    /** Look into the folder right away. */
    public static void refresh()
    {
        checked = 0L;
    }

    public static int count(int filter)
    {
        int count = 0;

        for (Skin skin : getSkins())
        {
            if (fits(skin, filter)) count += 1;
        }

        return count;
    }

    private static boolean fits(Skin skin, int filter)
    {
        return filter != CrowdVariant.SKINS_WIDE && filter != CrowdVariant.SKINS_SLIM || skin.slim() == (filter == CrowdVariant.SKINS_SLIM);
    }

    /**
     * A skin for somebody. Everyone likes one of them best, so a new skin in the folder changes the
     * clothes of a few people only, and not of the whole crowd.
     */
    public static Skin pick(int filter, long seed)
    {
        Skin best = null;
        long score = Long.MIN_VALUE;

        for (Skin skin : getSkins())
        {
            if (!fits(skin, filter)) continue;

            long like = CrowdAgent.mix(seed ^ skin.name().hashCode() * 0x9E3779B97F4A7C15L);

            if (best == null || like > score)
            {
                best = skin;
                score = like;
            }
        }

        return best;
    }

    private static void update()
    {
        File folder = getFolder();
        File wide = getFolder(false);
        File slim = getFolder(true);
        long stamp = folder.lastModified() * 31L * 31L + wide.lastModified() * 31L + slim.lastModified();

        if (stamp == CrowdSkins.stamp) return;

        List<Skin> list = scan();

        if (list.isEmpty())
        {
            paint(PAINTED);
            list = scan();
        }

        CrowdSkins.stamp = folder.lastModified() * 31L * 31L + wide.lastModified() * 31L + slim.lastModified();

        if (!list.equals(skins))
        {
            skins = list;
            revision += 1;
        }
    }

    private static List<Skin> scan()
    {
        List<Skin> list = new ArrayList<>();

        scan(getFolder(), FOLDER + "/", list);
        scan(getFolder(false), FOLDER + "/wide/", list);
        scan(getFolder(true), FOLDER + "/slim/", list);

        return list;
    }

    private static void scan(File folder, String path, List<Skin> list)
    {
        File[] files = folder.listFiles((file) -> file.isFile() && file.getName().toLowerCase().endsWith(".png"));

        if (files == null) return;

        java.util.Arrays.sort(files, (a, b) -> a.getName().compareTo(b.getName()));

        for (File file : files)
        {
            String key = file.getPath() + file.lastModified() + ":" + file.length();
            Boolean slim = KNOWN.get(key);

            if (slim == null)
            {
                try
                {
                    BufferedImage image = ImageIO.read(file);

                    if (image == null || image.getWidth() < 64 || image.getWidth() != image.getHeight() || image.getWidth() % 64 != 0)
                    {
                        /* Not a skin, or one from before 1.8 that nobody can wear as it is */
                        if (image != null && image.getWidth() == 64 && image.getHeight() == 32)
                        {
                            File modern = new File(getFolder(false), file.getName().substring(0, file.getName().length() - 4) + "_64.png");

                            if (!modern.exists()) ImageIO.write(modernize(image), "png", modern);
                        }

                        continue;
                    }

                    slim = isSlim(image);
                    KNOWN.put(key, slim);
                }
                catch (Exception e)
                {
                    System.err.println("[BBS Crowd] Couldn't read the skin " + file);

                    continue;
                }
            }

            list.add(new Skin(Link.assets(path + file.getName()), file.getName(), slim));
        }
    }

    /** The arms of slim skins are 3 pixels wide, which leaves a gap where the fourth one would be. */
    public static boolean isSlim(BufferedImage image)
    {
        int scale = image.getWidth() / 64;
        int first = image.getRGB(54 * scale, 20 * scale);
        boolean empty = true;
        boolean plain = true;

        for (int x = 54 * scale; x < 56 * scale; x++)
        {
            for (int y = 20 * scale; y < 32 * scale; y++)
            {
                int color = image.getRGB(x, y);

                if (color >>> 24 > 8) empty = false;
                if (color != first) plain = false;
            }
        }

        return empty || plain && ((first & 0xffffff) == 0 || (first & 0xffffff) == 0xffffff);
    }

    /** Skins from before 1.8 have one arm and one leg, used for both sides. */
    public static BufferedImage modernize(BufferedImage old)
    {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);

        for (int x = 0; x < 64; x++)
        {
            for (int y = 0; y < 32; y++) image.setRGB(x, y, old.getRGB(x, y));
        }

        mirror(image, 0, 16, 48);
        mirror(image, 40, 32, 48);

        return image;
    }

    private static void mirror(BufferedImage image, int from, int toX, int toY)
    {
        /* Each side is flipped, and the outer and inner ones trade places */
        int[][] sides = {{4, 0, 4, 4, 4, 0}, {8, 0, 4, 4, 8, 0}, {0, 4, 4, 12, 8, 4}, {4, 4, 4, 12, 4, 4}, {8, 4, 4, 12, 0, 4}, {12, 4, 4, 12, 12, 4}};

        for (int[] side : sides)
        {
            for (int x = 0; x < side[2]; x++)
            {
                for (int y = 0; y < side[3]; y++)
                {
                    image.setRGB(toX + side[4] + side[2] - 1 - x, toY + side[5] + y, image.getRGB(from + side[0] + x, 16 + side[1] + y));
                }
            }
        }
    }

    /** Paint some more people, half of them slim. */
    public static int paint(int count)
    {
        int painted = 0;
        int number = 0;

        while (painted < count && number < 10000)
        {
            boolean slim = number % 2 == 1;
            File file = new File(getFolder(slim), String.format("person_%03d.png", number));

            if (!file.exists())
            {
                try
                {
                    ImageIO.write(CrowdSkinPainter.paint(number, slim), "png", file);
                    painted += 1;
                }
                catch (IOException e)
                {
                    e.printStackTrace();

                    break;
                }
            }

            number += 1;
        }

        refresh();

        return painted;
    }
}
