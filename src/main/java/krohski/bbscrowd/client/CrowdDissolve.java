package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.sim.CrowdAgent;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.graphics.texture.TextureManager;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.utils.resources.Pixels;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Makes people evaporate: textures with more and more of their pixels gone, picked by noise. As the
 * holes are in the texture itself, shader packs have nothing to get wrong about it.
 */
public class CrowdDissolve
{
    private static final int LEVELS = 28;
    private static final int LIMIT = 240;
    /** How much of the way a pixel takes to go, so they don't just switch off */
    private static final float SOFTNESS = 0.1F;

    /** The ones used last are at the end */
    private static final Map<Link, Boolean> CREATED = new LinkedHashMap<>(16, 0.75F, true);
    private static final Set<Link> BROKEN = new HashSet<>();
    private static final int SIZE = 256;
    private static final Map<Integer, float[]> NOISE = new HashMap<>();

    /** @param fade from 0, which is gone, to 1 */
    public static Link get(Link texture, float fade)
    {
        int level = Math.max(1, Math.min(LEVELS, Math.round(fade * LEVELS)));

        if (texture == null || level == LEVELS || BROKEN.contains(texture)) return texture;

        TextureManager textures = BBSModClient.getTextures();
        Link link = new Link(BBSCrowd.MOD_ID + "_fade", level + "/" + texture.source + "/" + texture.path);
        Texture made = textures.textures.get(link);

        if (made != null && made.isValid())
        {
            CREATED.get(link);

            return link;
        }

        try
        {
            create(textures, link, texture, level / (float) LEVELS);
        }
        catch (Exception e)
        {
            BROKEN.add(texture);

            return texture;
        }

        CREATED.put(link, true);

        Iterator<Link> it = CREATED.keySet().iterator();

        while (CREATED.size() > LIMIT && it.hasNext())
        {
            Link old = it.next();

            it.remove();
            textures.delete(old);
        }

        return link;
    }

    private static void create(TextureManager textures, Link link, Link source, float fade) throws Exception
    {
        Pixels pixels = textures.getPixels(source);

        if (pixels == null) throw new IllegalStateException("No pixels");

        /* Small skins are cut into finer pieces than their own pixels */
        int scale = pixels.width <= 64 ? 4 : pixels.width <= 128 ? 2 : 1;
        int width = pixels.width * scale;
        int height = pixels.height * scale;
        int[] colors = pixels.getARGB();
        int sourceWidth = pixels.width;

        pixels.delete();

        if (colors.length < sourceWidth * (height / scale) || width > 2048 || height > 2048) throw new IllegalStateException("Not a picture to dissolve");

        Pixels result = Pixels.fromSize(width, height);
        ByteBuffer buffer = result.getBuffer();

        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < width; x++)
            {
                int color = colors[x / scale + y / scale * sourceWidth];
                float left = (fade * (1F + SOFTNESS) - getNoise(x, y, scale)) / SOFTNESS;
                int alpha = (int) ((color >>> 24) * Math.max(0F, Math.min(1F, left)));
                int at = (x + y * width) * 4;

                buffer.put(at, (byte) (color >> 16));
                buffer.put(at + 1, (byte) (color >> 8));
                buffer.put(at + 2, (byte) color);
                buffer.put(at + 3, (byte) alpha);
            }
        }

        result.rewindBuffer();

        Texture texture = textures.createTexture(link);

        texture.bind();
        texture.uploadTexture(result);
        texture.unbind();
    }

    /** It takes a while to work out, and is the same for every skin. */
    private static float getNoise(int x, int y, int scale)
    {
        float[] table = NOISE.computeIfAbsent(scale, (k) ->
        {
            float[] values = new float[SIZE * SIZE];

            for (int i = 0; i < values.length; i++) values[i] = noise(i % SIZE, i / SIZE, k);

            return values;
        });

        return table[(x & SIZE - 1) + (y & SIZE - 1) * SIZE];
    }

    /** Evenly spread from 0 to 1: single pixels, with clouds in them so that it eats its way through. */
    private static float noise(int x, int y, int scale)
    {
        float size = 4.5F * scale;
        float cloud = cloud(x / size, y / size);
        float grain = random(x, y);

        /* The sum of the two is mostly around the middle; this levels it out */
        float value = cloud * 0.5F + grain * 0.5F;

        value = value < 0.5F ? 2F * value * value : 1F - 2F * (1F - value) * (1F - value);

        return Math.max(0F, Math.min(1F, value));
    }

    private static float cloud(float x, float y)
    {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        float fx = x - ix;
        float fy = y - iy;

        fx = fx * fx * (3F - 2F * fx);
        fy = fy * fy * (3F - 2F * fy);

        float a = random(ix + 9001, iy) * (1F - fx) + random(ix + 9002, iy) * fx;
        float b = random(ix + 9001, iy + 1) * (1F - fx) + random(ix + 9002, iy + 1) * fx;

        return a * (1F - fy) + b * fy;
    }

    private static float random(int x, int y)
    {
        return (CrowdAgent.mix(x * 73856093L ^ y * 19349663L << 20) >>> 40) / (float) (1 << 24);
    }
}
