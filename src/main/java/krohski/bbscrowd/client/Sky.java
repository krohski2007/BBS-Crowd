package krohski.bbscrowd.client;

import mchorse.bbs_mod.camera.clips.misc.CurveClip;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.utils.clips.Clip;
import mchorse.bbs_mod.utils.iris.ShaderCurves;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import net.minecraft.world.World;

/**
 * Whether it's night, and whether it rains: by the curves of the film where it has some, and by the
 * world otherwise. The world only knows about right now, so that counts for the whole film.
 */
public class Sky
{
    private boolean night;
    private boolean rain;

    public static boolean isNight(World world)
    {
        return world != null && isNight(world.getLevelProperties().getTimeOfDay() / 1000D);
    }

    public static boolean isRaining(World world)
    {
        return world != null && world.getRainGradient(1F) > 0.2F;
    }

    /** Whether lights are of any use where the camera is. */
    public static boolean isDark(StageFrame frame, boolean underSky)
    {
        return underSky && frame.film && isNight(frame.world);
    }

    private static boolean isNight(double hours)
    {
        double at = ((hours % 24D) + 24D) % 24D;

        return at > 12.9D && at < 23.2D;
    }

    /** Look up; returns whether that changes anything. */
    public boolean update(World world)
    {
        /* What the film does to the sky right now says nothing about the world */
        boolean night = BBSRendering.getTimeOfDay() == null ? isNight(world) : this.night;
        boolean rain = BBSRendering.getWeather() == null ? isRaining(world) : this.rain;

        if (night == this.night && rain == this.rain) return false;

        this.night = night;
        this.rain = rain;

        return true;
    }

    public boolean isNight(Film film, int tick)
    {
        Double value = getCurve(film, ShaderCurves.SUN_ROTATION, tick);

        return value == null ? this.night : isNight(value);
    }

    public boolean isRaining(Film film, int tick)
    {
        Double value = getCurve(film, ShaderCurves.WEATHER, tick);

        return value == null ? this.rain : value > 0.2D;
    }

    /** What the film sets it to at that moment, or null when that's left to the world. */
    private static Double getCurve(Film film, String id, int tick)
    {
        if (film == null) return null;

        Double value = null;

        for (Clip clip : film.camera.get())
        {
            if (!(clip instanceof CurveClip curve) || !clip.enabled.get()) continue;

            for (KeyframeChannel<Double> channel : curve.channels.getChannels())
            {
                if (!channel.getId().equals(id) || channel.isEmpty()) continue;

                /* Next to the clip it's what it is at the end of it, as that's as good as any guess */
                double at = Math.max(0D, Math.min(clip.duration.get(), tick - clip.tick.get()));

                if (value == null || clip.isInside(tick)) value = channel.interpolate((float) at);
            }
        }

        return value;
    }
}
