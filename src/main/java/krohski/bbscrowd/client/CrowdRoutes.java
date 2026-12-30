package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdPointForm;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import org.joml.Vector3f;

/** Puts points onto the routes of a crowd, or the roads of the traffic. */
public class CrowdRoutes
{
    /** One more point after the last one, in the direction the route was going. */
    public static void addPoint(Form form, float gap)
    {
        Vector3f last = null;
        Vector3f previous = null;
        int route = 0;

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() instanceof CrowdPointForm point)
            {
                previous = route == point.route.get() ? last : null;
                route = point.route.get();
                last = new Vector3f(part.transform.get().translate).add(point.transform.get().translate);
            }
        }

        float x = 0F;
        float z = 0F;

        if (last != null)
        {
            Vector3f step = previous == null ? new Vector3f(0F, 0F, gap) : new Vector3f(last).sub(previous);

            step.y = 0F;

            if (step.length() < 0.5F) step.set(0F, 0F, gap);

            step.normalize(gap);
            x = last.x + step.x;
            z = last.z + step.z;
        }

        addPoint(form, route, x, z);
    }

    public static void addRoute(Form form, float half, boolean across)
    {
        int route = 0;

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() instanceof CrowdPointForm point)
            {
                route = Math.max(route, point.route.get() + 1);
            }
        }

        float offset = across ? 0F : route * half;

        addPoint(form, route, across && route > 0 ? -half : offset, across && route > 0 ? 0F : -half);
        addPoint(form, route, across && route > 0 ? half : offset, across && route > 0 ? 0F : half);
    }

    public static void addPoint(Form form, int route, float x, float z)
    {
        CrowdPointForm point = new CrowdPointForm();

        point.route.set(route);
        CrowdFormSection.addPart(form, point, x, z);
    }
}
