package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.FightForm;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.utils.pose.PoseTransform;

/** A horse. How its legs go follows from how far it has come. */
public class Steed
{
    /** From the ground to where a rider is put, in blocks */
    public static final float SEAT = 1.2F;

    public static final String[] COATS = {"brown", "chestnut", "black", "white", "grey", "pinto"};

    private static final String[] LEGS = {"back_left", "front_left", "back_right", "front_right"};
    /* When each of them is at the front, for walking, trotting and galloping */
    private static final float[][] BEATS = {{0F, 0.25F, 0.5F, 0.75F}, {0F, 0.5F, 0.5F, 0F}, {0F, 0.45F, 0.12F, 0.58F}};

    public final ModelForm form;
    public final FormFader fader;
    public final StubEntity entity = new StubEntity();

    private Steed(ModelForm form)
    {
        this.form = form;
        this.fader = new FormFader(form);
        this.entity.setForm(form);
    }

    /** @param texture what comes after "horse_" */
    private static Steed create(String texture, boolean saddle, boolean barding, boolean harness)
    {
        ModelForm form = Weapons.create("horses", "horse", "horse_" + texture);

        form.pose.get().getOrCreate("saddle").visible = saddle;
        form.pose.get().getOrCreate("barding").visible = barding;
        form.pose.get().getOrCreate("mask").visible = barding;
        form.pose.get().getOrCreate("harness").visible = harness;

        return new Steed(form);
    }

    public static Steed createRiding(long seed)
    {
        return create(pickCoat(seed), true, false, false);
    }

    public static Steed createPulling(long seed)
    {
        return create(pickCoat(seed), false, false, true);
    }

    public static Steed createWar(int color, boolean bones)
    {
        return bones ? create("bones", true, false, false) : create("war_" + FightForm.COLORS[Math.floorMod(color, FightForm.COLORS.length)], true, true, false);
    }

    private static String pickCoat(long seed)
    {
        return COATS[(int) Math.floorMod(seed >> 11, (long) COATS.length)];
    }

    private PoseTransform bone(String name)
    {
        return this.form.pose.get().getOrCreate(name);
    }

    private static float wave(double at)
    {
        return (float) Math.sin(at * Math.PI * 2D);
    }

    /**
     * @param around how many times the legs have gone around
     * @param speed in blocks per tick
     * @param time for what it does while it stands around
     * @return how far the back goes up and down, in blocks
     */
    public float update(double around, double speed, float time, long seed)
    {
        float trot = clamp((float) (speed - 0.11D) / 0.07F);
        float gallop = clamp((float) (speed - 0.25D) / 0.09F);
        float moving = clamp((float) speed / 0.04F);
        float swing = moving * (19F + trot * 7F + gallop * 15F);
        float fold = moving * (26F + trot * 22F + gallop * 34F);

        for (int i = 0; i < LEGS.length; i++)
        {
            double beat = gallop > 0.5F ? BEATS[2][i] : trot > 0.5F ? BEATS[1][i] : BEATS[0][i];
            double at = around + beat;
            float along = wave(at);
            /* Off the ground while it comes forward */
            float up = Math.max(0F, (float) Math.cos(at * Math.PI * 2D));
            boolean back = i % 2 == 0;

            this.bone("leg_" + LEGS[i]).rotate.x = rad(along * swing + (back ? -4F : 3F) * gallop + up * fold * 0.25F);
            this.bone("shin_" + LEGS[i]).rotate.x = rad(-up * fold);
        }

        float calm = 1F - moving;
        float breath = (float) Math.sin(time * 0.07F + (seed & 15L));
        /* Down to the grass every now and then */
        float graze = calm * clamp((float) Math.sin(time * 0.017F + (seed & 63L)) * 3F - 1.9F);
        float nod = moving * wave(around * (gallop > 0.5F ? 1D : 2D) + 0.1D) * (3F + gallop * 6F);

        this.bone("body").rotate.x = rad(gallop * wave(around + 0.06D) * 5.5F);
        this.bone("body").translate.y = moving * (0.35F * Math.abs(wave(around)) + gallop * (0.9F + wave(around + 0.3D) * 1.5F));
        this.bone("neck").rotate.x = rad(nod + gallop * 17F + graze * 62F + calm * breath * 1.5F);
        this.bone("neck").rotate.y = rad(calm * (1F - graze) * (float) Math.sin(time * 0.023F + (seed & 31L)) * 9F);
        this.bone("head").rotate.x = rad(-nod * 0.6F - gallop * 12F + graze * 6F);
        this.bone("tail").rotate.x = rad(-8F - trot * 12F - gallop * 34F + moving * wave(around * 2D) * 4F);
        this.bone("tail").rotate.y = rad((float) Math.sin(time * 0.11F + (seed & 7L)) * (9F + calm * 8F));

        return (this.bone("body").translate.y + gallop * wave(around + 0.06D) * 0.3F) / 16F;
    }

    private static float clamp(float value)
    {
        return Math.max(0F, Math.min(1F, value));
    }

    private static float rad(float degrees)
    {
        return (float) Math.toRadians(degrees);
    }
}
