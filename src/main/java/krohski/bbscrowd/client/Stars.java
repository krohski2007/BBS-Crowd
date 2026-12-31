package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.StageForm;
import krohski.bbscrowd.sim.Star;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;

import java.util.List;

/** Finds the ones it's all about: the replays that crowds and all the others react to. */
public class Stars
{
    public static void read(Film film, Replay self, String id, int tick, List<Star> out)
    {
        if (id.isEmpty()) return;

        if (!id.equals(StageForm.EVERYONE))
        {
            Replay replay = film.replays.getById(id);

            if (replay != null && replay != self && replay.enabled.get()) out.add(create(replay, tick));

            return;
        }

        /* Someone who has been taken out is still in there as far as the others are concerned */
        StringBuilder extras = new StringBuilder(",");

        for (Replay replay : film.replays.getList())
        {
            if (replay.form.get() instanceof StageForm form) extras.append(form.getExtras()).append(',');
        }

        for (Replay replay : film.replays.getList())
        {
            if (replay == self || !replay.enabled.get() || replay.relative.get() || replay.form.get() == null || replay.form.get() instanceof StageForm || extras.indexOf("," + replay.getId() + ",") >= 0) continue;

            out.add(create(replay, tick));
        }
    }

    private static Star create(Replay replay, int tick)
    {
        double x = replay.keyframes.x.interpolate(tick);
        double y = replay.keyframes.y.interpolate(tick);
        double z = replay.keyframes.z.interpolate(tick);
        double velocityX = x - replay.keyframes.x.interpolate(tick - 1);
        double velocityZ = z - replay.keyframes.z.interpolate(tick - 1);

        if (Math.hypot(velocityX, velocityZ) > 1.5D) velocityX = velocityZ = 0D;

        return new Star(x, y, z, velocityX, velocityZ);
    }
}
