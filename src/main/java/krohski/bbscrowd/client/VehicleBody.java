package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdVariant;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.RigBone;
import mchorse.bbs_mod.cubic.animation.ActionConfig;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The looks of one vehicle, with its wheels and its lights. */
public class VehicleBody
{
    private record Wheel(String bone, float radius, boolean steers)
    {}

    public final Form form;
    public final FormFader fader;
    public final StubEntity entity = new StubEntity();
    public final int generation;
    public final float scale;
    public final double length;
    public final double width;

    /** On a motorbike */
    private ModelForm rider;
    private final boolean own;
    private boolean police;
    private int offset;
    private ModelInstance model;
    private final List<Wheel> wheels = new ArrayList<>();
    private int tick = -1;
    /** Whether it has a siren, and whether that is on */
    public boolean siren;

    private VehicleBody(Form form, boolean own, int generation, float scale, double length, double width)
    {
        this.form = form;
        this.own = own;
        this.generation = generation;
        this.scale = scale;
        this.length = length;
        this.width = width;
        this.fader = new FormFader(form);
        this.entity.setForm(form);
    }

    public static VehicleBody create(CrowdVariant variant, int generation, long seed)
    {
        float scale = variant.scale.get();

        return new VehicleBody(CrowdFormRenderer.dress(variant, seed), false, generation, scale, variant.length.get() * scale, variant.width.get() * scale);
    }

    public static VehicleBody create(Vehicle vehicle, int generation, long seed)
    {
        ModelForm form = Weapons.create("vehicles", vehicle.id, vehicle.textures.get((int) Math.floorMod(seed >> 7, (long) vehicle.textures.size())));

        ModelForm rider = null;

        if (vehicle == Vehicle.BIKE)
        {
            rider = CrowdFormRenderer.createPerson(seed);
            ActionsConfig actions = new ActionsConfig();
            BodyPart part = new BodyPart("");

            actions.actions.put("idle", new ActionConfig("ride"));
            rider.actions.set(actions);
            part.setForm(rider);
            part.bone.set("seat");
            part.transform.get().translate.set(0F, -0.44F, 0.04F);
            form.parts.addBodyPart(part);
        }

        VehicleBody body = new VehicleBody(form, true, generation, 1F, vehicle.length, vehicle.width);

        body.rider = rider;
        body.police = vehicle == Vehicle.POLICE;
        body.offset = (int) Math.floorMod(seed >> 13, 16L);

        return body;
    }

    /** Red and blue take turns, with two flashes each. */
    public static boolean isFlashing(int tick, int light, int offset)
    {
        int at = Math.floorMod(tick + offset, 16);

        return light == 0 ? at < 3 || at >= 5 && at < 8 : at >= 8 && at < 11 || at >= 13;
    }

    public int getOffset()
    {
        return this.offset;
    }

    /** The rider's elbows are only welded when somebody can see them. */
    public void render(StageFrame frame, Runnable draw)
    {
        if (this.rider == null || frame.getDistance() < 6F && !frame.shadowPass) draw.run();
        else Joints.renderLoose(ModelFormRenderer.getModel(this.rider), draw);
    }

    /** Anything of the model that calls itself a wheel gets turned. */
    private void findWheels(ModelForm form)
    {
        ModelInstance model = ModelFormRenderer.getModel(form);

        if (model == this.model) return;

        this.model = model;
        this.wheels.clear();

        if (model == null || model.model == null) return;

        for (RigBone bone : model.model.getRigBones())
        {
            String name = bone.getBoneName().toLowerCase(Locale.ROOT);

            if (!name.contains("wheel") || name.contains("steer") || name.contains("wheels")) continue;

            float height = bone.getRestTranslation().y * model.getScale().y / (bone.isRotationInDegrees() ? 16F : 1F);

            this.wheels.add(new Wheel(bone.getBoneName(), height > 0.05F && height < 3F ? height : 0.4F, name.contains("front") || name.matches(".*wheel_?f[lr]?")));
        }
    }

    /**
     * @param way how far it has gone, in blocks
     * @param steer in degrees, to the right
     */
    public void update(int tick, double way, float steer, boolean brakes, World world)
    {
        if (this.tick != tick)
        {
            this.tick = tick;
            this.entity.setWorld(world);
            this.entity.update();
            this.form.update(this.entity);
        }

        if (!(this.form instanceof ModelForm form)) return;

        this.findWheels(form);

        for (Wheel wheel : this.wheels)
        {
            PoseTransform pose = form.pose.get().getOrCreate(wheel.bone());

            pose.rotate.x = (float) -(way / (wheel.radius() * this.scale) % (Math.PI * 2D));
            pose.rotate.y = wheel.steers() ? (float) -Math.toRadians(steer) : 0F;
        }

        if (this.own)
        {
            PoseTransform brake = form.pose.get().getOrCreate("brake");

            form.pose.get().getOrCreate("lights").lighting = 1F;
            brake.lighting = 1F;
            brake.visible = brakes;

            if (this.police)
            {
                for (int i = 0; i < 2; i++)
                {
                    PoseTransform light = form.pose.get().getOrCreate(i == 0 ? "siren_red" : "siren_blue");

                    light.lighting = 1F;
                    light.visible = this.siren && isFlashing(tick, i, this.offset);
                }
            }
        }
    }
}
