package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdPath;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Turns a crowd's form, as it is at some moment, into what the simulation works with. */
public class CrowdInputs
{
    /**
     * @param frame the form's place around the position
     * @param x the position that everything is counted from
     */
    public static CrowdInput read(CrowdForm form, Matrix4f frame, double x, double y, double z)
    {
        CrowdInput input = new CrowdInput();
        Map<Integer, List<double[]>> routes = new TreeMap<>();
        Map<Integer, List<double[]>> stops = new TreeMap<>();

        input.behavior = form.behavior.get();
        input.count = form.count.get();
        input.seed = form.seed.get();
        input.walkSpeed = form.walkSpeed.get();
        input.runSpeed = form.runSpeed.get();
        input.speedVariation = form.speedVariation.get();
        input.spacing = form.spacing.get();
        input.run = form.run.get();
        input.panic = form.panic.get();
        input.gather = form.gather.get();
        input.talkChance = form.talking.get() ? form.talkChance.get() : 0D;
        input.talkMin = Math.round(form.talkMin.get() * 20F);
        input.talkMax = Math.round(form.talkMax.get() * 20F);
        input.talkGroup = form.talkGroup.get();
        input.stopChance = form.stopChance.get();
        input.pathWidth = form.pathWidth.get();
        input.pathEnds = form.pathEnds.get();
        input.direction = form.direction.get();
        input.switchChance = form.switchChance.get();
        input.mingle = form.mingle.get();
        input.hurry = form.hurry.get();
        input.contact = form.contact.get();
        input.company = form.company.get();
        input.leaveChance = form.leaveChance.get();
        input.reactChance = form.reactChance.get();
        input.fadeTicks = form.fadeStyle.get() == CrowdForm.FADE_NONE ? 1 : Math.max(1, Math.round(form.fadeTime.get() * 20F));
        input.queueTicks = Math.round(form.queueTime.get() * 20F);
        input.columns = form.columns.get();
        input.rowGap = form.rowGap.get();
        input.hallSide = form.hallSide.get();
        input.walkers = form.walkers.get();
        input.aloneChance = form.aloneChance.get();
        input.radius = form.radius.get();
        input.x = x + frame.m30();
        input.y = y + frame.m31();
        input.z = z + frame.m32();

        for (BodyPart part : form.parts.getAllTyped())
        {
            Form child = part.getForm();

            if (child instanceof CrowdPointForm point)
            {
                Matrix4f matrix = getMatrix(frame, part, child);

                routes.computeIfAbsent(point.route.get(), (k) -> new ArrayList<>()).add(new double[] {x + matrix.m30(), y + matrix.m31(), z + matrix.m32()});

                if (point.stop.get() > 0F)
                {
                    stops.computeIfAbsent(point.route.get(), (k) -> new ArrayList<>()).add(new double[] {x + matrix.m30(), z + matrix.m32(), point.stop.get()});
                }
            }
            else if (child instanceof CrowdAreaForm area && area.enabled.get())
            {
                input.areas.add(createArea(area, getMatrix(frame, part, child), x, y, z));
            }
        }

        for (Map.Entry<Integer, List<double[]>> entry : routes.entrySet())
        {
            List<double[]> points = entry.getValue();

            if (points.size() > 1)
            {
                input.paths.add(new CrowdPath(points, form.pathEnds.get() == CrowdInput.END_LOOP, form.pathCurved.get()));

                for (double[] stop : stops.getOrDefault(entry.getKey(), List.of()))
                {
                    int route = input.paths.size() - 1;

                    input.stops.add(new double[] {route, input.paths.get(route).project(stop[0], stop[1]), stop[2]});
                }
            }
        }

        return input;
    }

    private static CrowdArea createArea(CrowdAreaForm area, Matrix4f matrix, double x, double y, double z)
    {
        /* Areas lie flat: only the turn about the vertical axis is taken from the transform */
        double scaleX = Math.hypot(matrix.m00(), matrix.m02());
        double scaleZ = Math.hypot(matrix.m20(), matrix.m22());
        double cos = scaleX <= 1.0E-6D ? 1D : matrix.m00() / scaleX;
        double sin = scaleX <= 1.0E-6D ? 0D : matrix.m02() / scaleX;

        return new CrowdArea(
            area.type.get(),
            x + matrix.m30(), y + matrix.m31(), z + matrix.m32(),
            area.sizeX.get() / 2D * scaleX, area.sizeZ.get() / 2D * scaleZ,
            cos, sin, area.radius.get() * scaleX, area.round.get()
        );
    }

    private static Matrix4f getMatrix(Matrix4f frame, BodyPart part, Form form)
    {
        return new Matrix4f(frame)
            .mul(part.transform.get().createMatrix())
            .mul(FormUtilsClient.getRenderer(form).createTransform().createMatrix());
    }
}
