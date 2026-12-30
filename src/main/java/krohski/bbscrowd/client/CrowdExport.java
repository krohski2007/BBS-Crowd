package krohski.bbscrowd.client;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.ui.film.UIFilmPanel;

import java.lang.reflect.Field;

/** Whether what is drawn right now ends up in a video. */
public class CrowdExport
{
    private static final Field PENDING = findPending();

    /**
     * The first frame of a video is drawn before BBS starts recording, while this action waits for
     * it. There is no other way to tell, so without the field only that frame shows the guides.
     */
    private static Field findPending()
    {
        try
        {
            Field field = BBSRendering.class.getDeclaredField("pendingExportResolutionAction");

            field.setAccessible(true);

            return field;
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return null;
        }
    }

    public static boolean isExporting(UIFilmPanel panel)
    {
        if (BBSModClient.getVideoRecorder().isRecording() || panel.recorder.isExporting())
        {
            return true;
        }

        try
        {
            return PENDING != null && PENDING.get(null) != null;
        }
        catch (IllegalAccessException e)
        {
            return false;
        }
    }
}
