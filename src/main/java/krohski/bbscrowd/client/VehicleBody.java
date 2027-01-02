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

    /* Horses */
    private List<Steed> steeds = List.of();
    private long seed;
    public boolean old;
    /** Two lanterns, which is all there was */
    public boolean lamps;
    /** How far ahead it's drawn, in blocks */
    public float shift;
    private double speed;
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
        if (vehicle.isOld()) return createOld(vehicle, generation, seed);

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

    /** Somebody on a horse, or on whatever one or two of them pull. */
    private static VehicleBody createOld(Vehicle vehicle, int generation, long seed)
    {
        boolean alone = vehicle == Vehicle.HORSE;
        List<Steed> steeds = new ArrayList<>();
        ModelForm form;

        if (alone)
        {
            steeds.add(Steed.createRiding(seed));
            form = steeds.get(0).form;
        }
        else
        {
            form = Weapons.create("horses", vehicle.id, vehicle.textures.get((int) Math.floorMod(seed >> 7, (long) vehicle.textures.size())));

            for (int i = 0; i < (vehicle == Vehicle.CARRIAGE ? 2 : 1); i++)
            {
                /* The two in front of a carriage look alike */
                Steed steed = Steed.createPulling(vehicle == Vehicle.CARRIAGE ? seed >> 3 << 3 : seed);

                Weapons.attach(form, steed.form, "horse").transform.get().translate.x = vehicle == Vehicle.CARRIAGE ? i == 0 ? -0.5F : 0.5F : 0F;
                steeds.add(steed);
            }

            if (vehicle == Vehicle.CART)
            {
                String[] loads = {"load_hay", "load_sacks", "load_barrels"};
                int load = (int) Math.floorMod(seed >> 17, 4L);

                for (int i = 0; i < loads.length; i++) form.pose.get().getOrCreate(loads[i]).visible = i == load;
            }
        }

        ModelForm rider = Costumes.createFolk(seed);
        ActionsConfig actions = new ActionsConfig();
        BodyPart part = Weapons.attach(form, rider, "seat");

        actions.actions.put("idle", new ActionConfig(alone ? "ride_horse" : "drive"));
        rider.actions.set(actions);
        part.transform.get().translate.set(0F, alone ? -0.39F : -0.38F, 0F);

        VehicleBody body = new VehicleBody(form, false, generation, 1F, vehicle.length, vehicle.width);

        body.rider = rider;
        body.steeds = steeds;
        body.old = true;
        body.lamps = vehicle == Vehicle.CARRIAGE;
        body.seed = seed;
        /* The middle is between the horse and what it pulls */
        body.shift = vehicle == Vehicle.CART ? -1.3F : vehicle == Vehicle.CARRIAGE ? -1.5F : 0F;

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

    /** In blocks per tick, for how the horses go. */
    public void setSpeed(double speed)
    {
        this.speed = speed;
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

        for (Steed steed : this.steeds)
        {
            /* Two of them are never quite in step */
            steed.update(way / 2.35D + this.steeds.indexOf(steed) * 0.13D, this.speed, tick, this.seed + this.steeds.indexOf(steed));
        }

        if (this.lamps) form.pose.get().getOrCreate("lights").lighting = 1F;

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
