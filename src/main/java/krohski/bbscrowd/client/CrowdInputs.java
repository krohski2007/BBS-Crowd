package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.FightSideForm;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.forms.TrafficSpotForm;
import krohski.bbscrowd.sim.ChaseInput;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdPath;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.TrafficInput;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Turns the forms of this addon, as they are at some moment, into what the simulation works with. */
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
        input.starLook = form.starLook.get();
        input.starFollow = form.surround.get();
        input.starFlee = form.flee.get();
        input.starRange = form.starRange.get();
        input.umbrellas = form.umbrellas.get();
        input.nightShare = form.nightShare.get();
        input.rain = form.rain.get();
        input.night = form.night.get();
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

    /** @see #read(CrowdForm, Matrix4f, double, double, double) */
    public static TrafficInput read(TrafficForm form, Matrix4f frame, double x, double y, double z)
    {
        TrafficInput input = new TrafficInput();
        Map<Integer, List<double[]>> routes = new TreeMap<>();

        input.count = form.count.get();
        input.seed = form.seed.get();
        input.speed = form.speed.get();
        input.speedVariation = form.speedVariation.get();
        input.gap = form.gap.get();
        input.stop = form.stop.get();
        input.oneWay = form.oneWay.get();
        input.keepLeft = form.keepLeft.get();
        input.laneWidth = form.laneWidth.get();
        input.lanes = form.lanes.get();
        input.fadeTicks = form.fadeStyle.get() == CrowdForm.FADE_NONE ? 1 : Math.max(1, Math.round(form.fadeTime.get() * 20F));
        input.mingle = form.mingle.get();
        input.rain = form.rain.get();
        input.night = form.night.get();
        input.nightShare = form.nightShare.get();
        input.lights = form.lights.get();
        input.greenTicks = Math.max(20, Math.round(form.greenTime.get() * 20F));
        input.y = y + frame.m31();

        for (Vehicle vehicle : Vehicle.values())
        {
            input.kinds.add(new TrafficInput.Kind(vehicle.length, vehicle.width, vehicle.getWeight(form), vehicle == Vehicle.BIKE, vehicle.carries));
        }

        for (CrowdVariant variant : form.variants.getAllTyped())
        {
            float scale = variant.scale.get();

            input.kinds.add(new TrafficInput.Kind(variant.length.get() * scale, variant.width.get() * scale, variant.getForm() == null ? 0 : variant.weight.get(), variant.width.get() < 1.1F));
        }

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() instanceof CrowdPointForm point)
            {
                Matrix4f matrix = getMatrix(frame, part, point);

                routes.computeIfAbsent(point.route.get(), (k) -> new ArrayList<>()).add(new double[] {x + matrix.m30(), y + matrix.m31(), z + matrix.m32()});
            }
        }

        for (List<double[]> points : routes.values())
        {
            if (points.size() > 1) input.paths.add(new CrowdPath(points, form.loop.get(), form.curved.get()));
        }

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (!(part.getForm() instanceof TrafficSpotForm spot) || input.paths.isEmpty()) continue;

            Matrix4f matrix = getMatrix(frame, part, spot);

            input.spots.add(createSpot(input, spot, x + matrix.m30(), y + matrix.m31(), z + matrix.m32()));
        }

        return input;
    }

    /** It belongs to whichever road is the closest one. */
    private static TrafficInput.Spot createSpot(TrafficInput input, TrafficSpotForm spot, double x, double y, double z)
    {
        double[] sample = new double[5];
        double best = Double.MAX_VALUE;
        double at = 0D;
        double side = 0D;
        int route = 0;

        for (int i = 0; i < input.paths.size(); i++)
        {
            double along = input.paths.get(i).project(x, z);

            input.paths.get(i).sample(along, sample);

            double dx = x - sample[0];
            double dz = z - sample[2];
            double distance = Math.hypot(dx, dz);

            if (distance < best)
            {
                best = distance;
                at = along;
                side = dx * -sample[4] + dz * sample[3];
                route = i;
            }
        }

        boolean option = spot.type.get() == TrafficInput.STOP ? spot.cars.get() : spot.light.get();

        return new TrafficInput.Spot(spot.type.get(), route, at, side, x, y, z, spot.enabled.get(), option, spot.people.get(), Math.round(spot.time.get() * 20F));
    }

    /** @see #read(CrowdForm, Matrix4f, double, double, double) */
    public static ChaseInput read(ChaseForm form, Matrix4f frame, double x, double y, double z)
    {
        ChaseInput input = new ChaseInput();
        List<double[]> points = new ArrayList<>();

        input.seed = form.seed.get();
        input.running = form.running.get();
        input.caught = form.caught.get();
        input.ending = form.ending.get();
        input.speed = form.speed.get();
        input.gap = form.gap.get();
        input.runners = form.runners.get();
        input.drives = form.drives.get();
        input.cops = form.cops.get();
        input.cars = form.cars.get();
        input.carLength = Vehicle.POLICE.length;
        input.carWidth = Vehicle.POLICE.width;
        input.runnerLength = Vehicle.CAR.length;
        input.runnerWidth = Vehicle.CAR.width;
        input.fadeTicks = form.fadeStyle.get() == CrowdForm.FADE_NONE ? 1 : Math.max(1, Math.round(form.fadeTime.get() * 20F));
        input.mingle = form.mingle.get();

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() instanceof CrowdPointForm point)
            {
                Matrix4f matrix = getMatrix(frame, part, point);

                points.add(new double[] {x + matrix.m30(), y + matrix.m31(), z + matrix.m32()});
            }
        }

        if (points.size() > 1) input.path = new CrowdPath(points, form.loop.get(), form.curved.get());

        return input;
    }

    /** @see #read(CrowdForm, Matrix4f, double, double, double) */
    public static FightInput read(FightForm form, Matrix4f frame, double x, double y, double z)
    {
        FightInput input = new FightInput();

        input.style = form.style.get();
        input.outcome = form.outcome.get();
        input.seed = form.seed.get();
        input.fighting = form.fighting.get();
        input.pace = form.pace.get();
        input.width = form.width.get();
        input.walkSpeed = form.walkSpeed.get();
        input.runSpeed = form.runSpeed.get();
        input.bodyTicks = Math.round(form.bodyTime.get() * 20F);
        input.fadeTicks = form.fadeStyle.get() == CrowdForm.FADE_NONE ? 1 : Math.max(1, Math.round(form.fadeTime.get() * 20F));
        input.warmup = Math.round(form.warmup.get() * 20F);
        input.covers = form.covers.get();
        input.against = form.against.get();
        input.mingle = form.mingle.get();

        for (int i = 0; i < 2; i++)
        {
            FightInput.Side side = input.sides[i];
            /* Until there is a marker for it */
            Matrix4f matrix = new Matrix4f(frame).translate(0F, 0F, i == 0 ? -8F : 8F);

            for (BodyPart part : form.parts.getAllTyped())
            {
                if (part.getForm() instanceof FightSideForm marker && marker.side.get() == i)
                {
                    matrix = getMatrix(frame, part, marker);

                    break;
                }
            }

            side.x = x + matrix.m30();
            side.y = y + matrix.m31();
            side.z = z + matrix.m32();
            side.count = form.sides[i].count.get();
            side.weapon = form.sides[i].weapon.get();
            side.retreat = form.sides[i].retreat.get();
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
