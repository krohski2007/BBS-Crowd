package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.TrafficCar;
import krohski.bbscrowd.sim.TrafficInput;
import krohski.bbscrowd.sim.TrafficSimulation;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Draws the traffic. */
public class TrafficFormRenderer extends StageRenderer<TrafficForm, TrafficInput>
{
    private final List<VehicleBody> bodies = new ArrayList<>();
    private final Troupe passengers = new Troupe();
    private final RoadSigns signs = new RoadSigns();
    private int revision = -1;
    private int bodySeed;

    public TrafficFormRenderer(TrafficForm form)
    {
        super(form);
    }

    @Override
    protected Act<TrafficInput> createAct()
    {
        return new TrafficSimulation();
    }

    @Override
    protected TrafficInput createInput()
    {
        return new TrafficInput();
    }

    @Override
    protected TrafficInput readForm(TrafficForm form, Matrix4f frame, double x, double y, double z)
    {
        return CrowdInputs.read(form, frame, x, y, z);
    }

    @Override
    protected int getLiveKey()
    {
        return this.form.seed.get() * 31 + this.form.lanes.get() * 7 + (this.form.oneWay.get() ? 1 : 0) + (this.form.keepLeft.get() ? 2 : 0);
    }

    @Override
    protected void resetBodies()
    {
        /* Which kind of vehicle it is may have changed as well */
        this.bodies.clear();
        this.passengers.reset();
    }

    @Override
    protected void clearBodies()
    {
        this.bodies.clear();
        this.passengers.clear();
    }

    @Override
    protected void renderInUI(UIContext context, int x1, int y1, int x2, int y2)
    {
        CrowdPresets.renderPicture(this.form, CrowdPresets.getPicture(this.form), context, x1, y1, x2, y2);
    }

    @Override
    protected StageFrame createFrame(FormRenderingContext context, boolean film, int tick, float between, double x, double y, double z)
    {
        return new StageFrame(context, film, tick, between, x, y, z, this.isRelative(), this.form.shadows.get(), this.form.renderDistance.get(), this.form.lighting.get());
    }

    @Override
    protected void renderGuides(MatrixStack stack, TrafficInput input, double x, double y, double z)
    {
        CrowdGuides.renderPaths(stack, input.paths, input.getHalfWidth() * 2D, x, y, z);
    }

    @Override
    protected void renderAct(StageFrame frame, Act<?> act)
    {
        TrafficSimulation traffic = (TrafficSimulation) act;
        List<TrafficCar> cars = traffic.cars;
        TrafficInput input = traffic.getInput();
        Glow glow = new Glow(frame);
        RoadEffects effects = new RoadEffects(frame);
        boolean dark = input != null && (input.night || Sky.isDark(frame, this.form.autoSky.get()));
        boolean lit = dark || input != null && input.rain;
        MatrixStack stack = frame.stack;
        float between = frame.between;
        boolean smooth = this.form.fadeStyle.get() == CrowdForm.FADE_SMOOTH;

        if (!frame.picking)
        {
            this.updateBodies(cars.size());
            this.signs.render(this, frame, traffic, input, glow, dark);
        }

        for (int i = 0; i < cars.size(); i++)
        {
            TrafficCar car = cars.get(i);
            float fade = Lerps.lerp(car.prevFade, car.fade, between);

            if (car.hiddenUntil != 0 && car.prevFade <= 0F || fade <= 0.02F) continue;

            double x = Lerps.lerp(car.prevX, car.x, between);
            double y = Lerps.lerp(car.prevY, car.y, between);
            double z = Lerps.lerp(car.prevZ, car.z, between);
            float yaw = Lerps.lerp(car.prevYaw, car.yaw, between);

            frame.push(x, y, z);

            if (!frame.isVisible(6F))
            {
                stack.pop();

                continue;
            }

            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));

            if (frame.picking)
            {
                CrowdGuides.pickBox(stack, -0.9F, 0F, -2F, 0.9F, 1.5F, 2F);
                stack.pop();

                continue;
            }

            VehicleBody body = this.getBody(i, car);

            if (car.isWreck() && !frame.shadowPass) effects.add(car, x, y, z, yaw, (float) body.length, fade);

            stack.pop();
            this.drawShadows(frame, body, x, y, z, yaw, fade);
            frame.push(x, y, z);
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-Lerps.lerp(car.prevPitch, car.pitch, between)));
            stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(Lerps.lerp(car.prevRoll, car.roll, between)));
            stack.scale(body.scale, body.scale, body.scale);

            body.siren = false;
            body.setSpeed(car.way - car.prevWay);
            stack.translate(0F, 0F, body.shift);
            body.update(frame.tick, Lerps.lerp(car.prevWay, car.way, between), Lerps.lerp(car.prevSteer, car.steer, between), Lerps.lerp(car.prevBrake, car.brake, between) > 0.5F, frame.world);

            if (!smooth) body.fader.fade(fade);

            if (body.form instanceof ModelForm || fade > 0.5F)
            {
                body.render(frame, () -> this.renderOne(frame, body.form, body.entity, frame.getLight(x, y + 0.5D, z), frame.context.overlay, smooth && fade < 1F ? mulAlpha(frame.context.color, fade) : frame.context.color));
            }

            if (body.old)
            {
                if (body.lamps && dark && !frame.shadowPass) addLanterns(glow, fade);
            }
            else if (lit && !car.isWreck() && !frame.shadowPass) addHeadlights(glow, body, fade * (dark ? 1F : 0.35F), dark);

            stack.pop();
        }

        this.passengers.render(this, frame, traffic.stops.people, traffic.stops::getLog, this::createPassenger, 0.05F, smooth, Set.of(), 0);

        if (frame.picking) return;

        effects.draw();
        glow.draw();
    }

    private CrowdBody createPassenger(int index, CrowdAgent agent)
    {
        long seed = FormFader.createSeed(this.form.seed.get() * 3 + 17, index, People.getGeneration(agent));
        CrowdBody body = new CrowdBody(null, this.form.carriages.get() > 0 && this.form.cars.get() == 0 ? Costumes.createFolk(seed) : CrowdFormRenderer.createPerson(seed), index, People.getGeneration(agent), seed, false);
        double look = agent.getTrait(41);

        body.carry(agent.getTrait(40) < 0.55D ? Carried.pick(0, look) : null, true, agent.getTrait(42));

        return body;
    }

    /** Where the stack is at the vehicle, which looks along Z. */
    static void addHeadlights(Glow glow, VehicleBody body, float strength, boolean dark)
    {
        float front = (float) body.length / 2F / body.scale;
        float side = (float) body.width / 2F / body.scale * 0.68F;
        boolean bike = body.width < 1.1D;

        for (int i = bike ? 1 : 0; i < 2; i++)
        {
            float x = bike ? 0F : i == 0 ? -side : side;

            glow.addBeam(x, 0.66F, front, 7.5F, strength);
            glow.addHalo(x, 0.66F, front + 0.06F, 0.5F, 0xfff4d8, 0.55F * strength);

            if (dark) glow.addHalo(x, 0.68F, -front - 0.06F, 0.34F, 0xff3a28, 0.4F * strength);
        }

        if (!dark) return;

        /* A bright patch close by, and a weaker one further down the road */
        glow.addPool(0F, 0.04F, front + 4F, bike ? 1.3F : 2.1F, 3.6F, 0xffedc4, 0.34F * strength);
        glow.addPool(0F, 0.045F, front + 6.5F, bike ? 1.8F : 2.9F, 6F, 0xffedc4, 0.2F * strength);
    }

    private static void addLanterns(Glow glow, float strength)
    {
        for (int i = -1; i <= 1; i += 2)
        {
            glow.addHalo(i * 0.72F, 1.46F, 0.58F, 0.5F, 0xffc46a, 0.7F * strength);
            glow.addPool(i * 0.9F, 0.04F, 1.2F, 2.6F, 2.6F, 0xffb45a, 0.3F * strength);
        }
    }

    /** Shadows are round, so a car gets a row of them. */
    static void drawShadows(StageFrame frame, VehicleBody body, double x, double y, double z, float yaw, float fade)
    {
        double radius = body.width * 0.62D;
        double half = Math.max(0D, body.length / 2D - radius * 0.7D);
        int count = Math.max(1, (int) Math.ceil(half * 2D / (radius * 0.9D)) + 1);
        double dirX = -Math.sin(Math.toRadians(yaw));
        double dirZ = Math.cos(Math.toRadians(yaw));

        for (int i = 0; i < count; i++)
        {
            double along = count == 1 ? 0D : -half + half * 2D * i / (count - 1);
            double sx = x + dirX * along;
            double sz = z + dirZ * along;

            frame.push(sx, y, sz);
            frame.drawShadow(sx, y, sz, (float) radius, fade * fade * 0.7F);
            frame.stack.pop();
        }
    }

    /* Looks */

    private void updateBodies(int count)
    {
        if (this.revision != this.form.variants.getRevision() || this.bodySeed != this.form.seed.get())
        {
            this.revision = this.form.variants.getRevision();
            this.bodySeed = this.form.seed.get();
            this.clearBodies();
        }

        while (this.bodies.size() < count)
        {
            this.bodies.add(null);
        }
    }

    private VehicleBody getBody(int index, TrafficCar car)
    {
        VehicleBody body = this.bodies.get(index);
        int generation = car.generation - (car.hiddenUntil != 0 ? 1 : 0);

        if (body == null || body.generation != generation)
        {
            long seed = FormFader.createSeed(this.bodySeed, index, generation);
            Vehicle[] vehicles = Vehicle.values();
            List<CrowdVariant> variants = this.form.variants.getAllTyped();
            int own = car.kind - vehicles.length;

            body = own >= 0 && own < variants.size() && variants.get(own).getForm() != null
                ? VehicleBody.create(variants.get(own), generation, seed)
                : VehicleBody.create(vehicles[own >= 0 ? 0 : car.kind], generation, seed);
            this.bodies.set(index, body);
        }

        return body;
    }
}
