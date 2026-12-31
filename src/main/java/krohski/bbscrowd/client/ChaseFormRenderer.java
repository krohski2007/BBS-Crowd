package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.StageForm;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.ChaseInput;
import krohski.bbscrowd.sim.ChaseSimulation;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdPath;
import krohski.bbscrowd.sim.ModeLog;
import krohski.bbscrowd.sim.TrafficCar;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Draws a chase: whoever runs away, the police on foot, and their cars. */
public class ChaseFormRenderer extends StageRenderer<ChaseForm, ChaseInput> implements People
{
    /** What the numbers of the police start with */
    private static final int COPS = 1000;

    /**
     * The way a replay takes, as far as anyone can follow it.
     *
     * @param distances how far along it the replay is at every tick
     */
    private record Trail(String replay, CrowdPath path, double[] distances)
    {}

    private final Troupe runners = new Troupe();
    private final Troupe cops = new Troupe();
    private final List<VehicleBody> cars = new ArrayList<>();
    private VehicleBody getaway;
    private Trail trail;
    private int key;

    public ChaseFormRenderer(ChaseForm form)
    {
        super(form);
    }

    @Override
    protected Act<ChaseInput> createAct()
    {
        return new ChaseSimulation();
    }

    @Override
    protected ChaseInput createInput()
    {
        return new ChaseInput();
    }

    @Override
    protected ChaseInput readForm(ChaseForm form, Matrix4f frame, double x, double y, double z)
    {
        return CrowdInputs.read(form, frame, x, y, z);
    }

    @Override
    protected void complete(ChaseInput input, ChaseForm form, int tick)
    {
        super.complete(input, form, tick);

        if (input.stars.isEmpty()) return;

        Trail trail = this.getTrail(this.getController().film, form.star.get());

        if (trail == null) return;

        input.path = trail.path();
        input.trail = trail.distances()[Math.min(trail.distances().length - 1, tick)];
        input.drives = false;
    }

    /** Everything the replay does, from one end of the film to the other. */
    private Trail getTrail(Film film, String id)
    {
        Replay replay = id.equals(StageForm.EVERYONE) ? null : film.replays.getById(id);

        if (this.trail != null && this.trail.replay().equals(id)) return this.trail;

        if (replay == null)
        {
            /* The first one there is */
            for (Replay other : film.replays.getList())
            {
                if (other != this.getReplay() && other.enabled.get() && !other.relative.get() && other.form.get() != null && !(other.form.get() instanceof StageForm))
                {
                    replay = other;

                    break;
                }
            }
        }

        if (replay == null) return null;

        List<double[]> points = new ArrayList<>();
        int length = Math.max(20, film.calculateDuration() + 200);
        double[] distances = new double[length + 1];
        double way = 0D;
        double[] last = null;
        /* Some way behind it, for the others to stand on from the start */
        double yaw = Math.toRadians(replay.keyframes.bodyYaw.interpolate(0F));
        double x = replay.keyframes.x.interpolate(0F);
        double y = replay.keyframes.y.interpolate(0F);
        double z = replay.keyframes.z.interpolate(0F);

        for (int tick = 1; tick <= length; tick++)
        {
            double dx = replay.keyframes.x.interpolate(tick) - x;
            double dz = replay.keyframes.z.interpolate(tick) - z;

            if (Math.hypot(dx, dz) > 0.6D)
            {
                yaw = Math.atan2(-dx, dz);

                break;
            }
        }

        last = new double[] {x + Math.sin(yaw), y, z - Math.cos(yaw)};
        points.add(last);

        for (int tick = 0; tick <= length; tick++)
        {
            double[] point = {replay.keyframes.x.interpolate(tick), replay.keyframes.y.interpolate(tick), replay.keyframes.z.interpolate(tick)};
            double step = Math.hypot(point[0] - last[0], point[2] - last[2]);

            /* Not every little move of someone who stands around */
            if (step > 0.4D)
            {
                way += step;
                points.add(point);
                last = point;
                step = 0D;
            }

            distances[tick] = way + (points.size() > 1 ? step : 0D);
        }

        if (points.size() < 2) points.add(new double[] {x, y, z});

        /* It never goes back: what was a step too far is made up for by the next one */
        for (int tick = 1; tick <= length; tick++) distances[tick] = Math.max(distances[tick], distances[tick - 1]);

        this.trail = new Trail(id, new CrowdPath(points, false, false), distances);

        return this.trail;
    }

    @Override
    protected int getLiveKey()
    {
        int key = this.form.seed.get();

        for (int value : new int[] {this.form.runners.get(), this.form.drives.get() ? 1 : 0, this.form.cops.get(), this.form.cars.get(), this.form.ending.get(), this.form.loop.get() ? 1 : 0}) key = key * 31 + value;

        return key;
    }

    @Override
    protected void resetBodies()
    {
        this.trail = null;
        this.runners.reset();
        this.cops.reset();
    }

    @Override
    protected void clearBodies()
    {
        this.runners.clear();
        this.cops.clear();
        this.cars.clear();
        this.getaway = null;
    }

    @Override
    protected void renderInUI(UIContext context, int x1, int y1, int x2, int y2)
    {
        CrowdPresets.renderPicture(this.form, this.form.drives.get() ? "pursuit" : "chase", context, x1, y1, x2, y2);
    }

    @Override
    protected StageFrame createFrame(FormRenderingContext context, boolean film, int tick, float between, double x, double y, double z)
    {
        return new StageFrame(context, film, tick, between, x, y, z, this.isRelative(), this.form.shadows.get(), this.form.renderDistance.get(), this.form.lighting.get());
    }

    @Override
    protected void renderGuides(MatrixStack stack, ChaseInput input, double x, double y, double z)
    {
        if (input.path != null) CrowdGuides.renderPaths(stack, List.of(input.path), input.hasTrail() ? 0D : 3D, x, y, z);
    }

    /* People */

    @Override
    public List<Person> getPeople(Act<?> act)
    {
        ChaseSimulation chase = (ChaseSimulation) act;
        List<Person> people = new ArrayList<>();

        for (int i = 0; i < chase.runners.size(); i++) people.add(new Person(i, chase.runners.get(i)));
        for (int i = 0; i < chase.cops.size(); i++) people.add(new Person(COPS + i, chase.cops.get(i)));

        return people;
    }

    @Override
    public ModeLog getLog(Act<?> act, int id)
    {
        return ((ChaseSimulation) act).getLog(id >= COPS, id % COPS);
    }

    @Override
    public CrowdBody createBody(int id, CrowdAgent agent)
    {
        return id >= COPS ? this.createCop(id - COPS, agent) : this.createRunner(id, agent);
    }

    @Override
    public float getSizeVariation()
    {
        return this.form.sizeVariation.get();
    }

    @Override
    public float getAnimationSpeed()
    {
        return 1F;
    }

    @Override
    public ValueString getTakenOut()
    {
        return this.form.takenOut;
    }

    private CrowdBody createRunner(int index, CrowdAgent agent)
    {
        return this.create(index, agent, 1, "thief_", null);
    }

    private CrowdBody createCop(int index, CrowdAgent agent)
    {
        return this.create(index, agent, 2, "police_", this.form.guns.get() ? Weapon.PISTOL : null);
    }

    private CrowdBody create(int index, CrowdAgent agent, int side, String skin, Weapon weapon)
    {
        int generation = People.getGeneration(agent);
        long seed = FormFader.createSeed(this.form.seed.get() * 2 + side, index, generation);
        CrowdVariant variant = CrowdFormRenderer.pickVariant(this.form.variants, seed, side);
        Form form;

        if (variant != null) form = CrowdFormRenderer.dress(variant, seed);
        else
        {
            ModelForm model = new ModelForm();

            model.model.set(CrowdModels.toLight(CrowdModels.WIDE));
            model.texture.set(new Link(BBSCrowd.MOD_ID, "textures/fighters/" + skin + (1 + Math.floorMod(index + this.form.seed.get(), 3)) + ".png"));
            form = model;
        }

        CrowdBody body = new CrowdBody(variant, form, index, generation, seed, false, weapon);

        body.color = weapon == null ? -1 : 0;

        return body;
    }

    /* Drawing */

    @Override
    protected void renderAct(StageFrame frame, Act<?> act)
    {
        ChaseSimulation chase = (ChaseSimulation) act;
        boolean smooth = this.form.fadeStyle.get() == CrowdForm.FADE_SMOOTH;
        Set<String> takenOut = People.parse(this.form.takenOut.get());
        Glow glow = new Glow(frame);
        boolean dark = Sky.isDark(frame, this.form.autoSky.get());
        int key = (this.form.variants.getRevision() * 31 + this.form.seed.get()) * 31 + (this.form.guns.get() ? 1 : 0);

        if (this.key != key)
        {
            this.key = key;
            this.clearBodies();
        }

        while (this.cars.size() < chase.cars.size()) this.cars.add(VehicleBody.create(Vehicle.POLICE, 0, FormFader.createSeed(this.form.seed.get(), this.cars.size(), 7)));

        if (this.getaway == null) this.getaway = VehicleBody.create(Vehicle.CAR, 0, FormFader.createSeed(this.form.seed.get(), 99, 7));

        for (int i = 0; i < chase.cars.size(); i++) this.renderCar(frame, chase.cars.get(i), this.cars.get(i), glow, smooth, dark, true);

        if (chase.getaway != null) this.renderCar(frame, chase.getaway, this.getaway, glow, smooth, dark, false);

        this.runners.render(this, frame, chase.runners, (i) -> chase.getLog(false, i), this::createRunner, this.form.sizeVariation.get(), smooth, takenOut, 0);
        this.cops.render(this, frame, chase.cops, (i) -> chase.getLog(true, i), this::createCop, this.form.sizeVariation.get(), smooth, takenOut, COPS);

        if (!frame.picking) glow.draw();
    }

    private void renderCar(StageFrame frame, TrafficCar car, VehicleBody body, Glow glow, boolean smooth, boolean dark, boolean police)
    {
        float between = frame.between;
        float fade = Lerps.lerp(car.prevFade, car.fade, between);

        if (fade <= 0.02F) return;

        MatrixStack stack = frame.stack;
        double x = Lerps.lerp(car.prevX, car.x, between);
        double y = Lerps.lerp(car.prevY, car.y, between);
        double z = Lerps.lerp(car.prevZ, car.z, between);
        float yaw = Lerps.lerp(car.prevYaw, car.yaw, between);

        frame.push(x, y, z);

        boolean visible = frame.isVisible(6F);

        if (!visible || frame.picking)
        {
            if (visible)
            {
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                CrowdGuides.pickBox(stack, -0.9F, 0F, -2F, 0.9F, 1.5F, 2F);
            }

            stack.pop();

            return;
        }

        stack.pop();
        TrafficFormRenderer.drawShadows(frame, body, x, y, z, yaw, fade);
        frame.push(x, y, z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-Lerps.lerp(car.prevPitch, car.pitch, between)));
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(Lerps.lerp(car.prevRoll, car.roll, between)));
        body.siren = police;
        body.update(frame.tick, Lerps.lerp(car.prevWay, car.way, between), Lerps.lerp(car.prevSteer, car.steer, between), Lerps.lerp(car.prevBrake, car.brake, between) > 0.5F, frame.world);

        if (!smooth) body.fader.fade(fade);

        body.render(frame, () -> this.renderOne(frame, body.form, body.entity, frame.getLight(x, y + 0.5D, z), frame.context.overlay, smooth && fade < 1F ? mulAlpha(frame.context.color, fade) : frame.context.color));

        if (!frame.shadowPass)
        {
            if (dark) TrafficFormRenderer.addHeadlights(glow, body, fade, true);
            if (police) addSiren(glow, body, frame.tick, fade, dark);
        }

        stack.pop();
    }

    /** The flashes on the roof, and at night all around the car. */
    private static void addSiren(Glow glow, VehicleBody body, int tick, float fade, boolean dark)
    {
        for (int i = 0; i < 2; i++)
        {
            if (!VehicleBody.isFlashing(tick, i, body.getOffset())) continue;

            int color = i == 0 ? 0xff2a20 : 0x2a6cff;
            float x = i == 0 ? -0.38F : 0.38F;

            glow.addHalo(x, 1.66F, 0F, dark ? 1.5F : 0.8F, color, (dark ? 0.75F : 0.5F) * fade);

            if (dark) glow.addPool(x * 3F, 0.05F, 0F, 5F, 5F, color, 0.28F * fade);
        }
    }
}
