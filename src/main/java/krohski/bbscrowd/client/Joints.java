package krohski.bbscrowd.client;

import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Welded elbows and knees look good, but BBS has to put them together again for everyone in every
 * frame, which takes most of the time a crowd costs. Only those close by get them; the others are
 * drawn straight from the graphics card's memory, and nobody can tell from over there.
 */
public class Joints
{
    private static final Field WELDS = findWelds();

    /** How close someone has to be, and how many of them there may be before it gets less */
    private static final float REACH = 10F;
    private static final int LIMIT = 16;

    private float reach = REACH;
    private int count;

    private static Field findWelds()
    {
        try
        {
            Field field = ModelInstance.class.getDeclaredField("weldBindings");

            field.setAccessible(true);

            return field;
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return null;
        }
    }

    /** Everyone has been drawn: get along with what there is time for. */
    public void finish(StageFrame frame)
    {
        Batch.flush();

        if (frame.shadowPass || frame.picking) return;

        if (this.count > LIMIT) this.reach = Math.max(2F, this.reach * 0.9F);
        else if (this.count < LIMIT * 3 / 4) this.reach = Math.min(REACH, this.reach * 1.05F);

        this.count = 0;
    }

    public void render(StageFrame frame, Form form, Runnable draw)
    {
        if (!(form instanceof ModelForm model))
        {
            draw.run();

            return;
        }

        Batch.setDistance(frame);

        boolean welded = !frame.shadowPass && frame.getDistance() < this.reach;

        if (welded)
        {
            this.count += 1;
            draw.run();
        }
        else
        {
            renderLoose(ModelFormRenderer.getModel(model), draw);
        }
    }

    /** Draw something while given model has no welds. */
    public static void renderLoose(ModelInstance model, Runnable draw)
    {
        List<?> welds = model == null || WELDS == null ? null : model.getWeldBindings();

        if (welds == null || welds.isEmpty())
        {
            draw.run();

            return;
        }

        try
        {
            WELDS.set(model, List.of());
            draw.run();
        }
        catch (IllegalAccessException e)
        {
            draw.run();
        }
        finally
        {
            try
            {
                WELDS.set(model, welds);
            }
            catch (IllegalAccessException e)
            {}
        }
    }
}
