package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.utils.pose.PoseTransform;

import java.util.List;

/** Puts things into people's hands. */
public class Weapons
{
    /** How far the string of a bow gets drawn, in pixels, and how long half of it is */
    private static final float DRAW = 14F;
    private static final float STRING = 11F;

    /** One of the addon's own models. */
    public static ModelForm create(String folder, String name, String texture)
    {
        ModelForm form = new ModelForm();

        form.model.set("crowd/" + folder + "/" + name);
        form.texture.set(new Link(BBSCrowd.MOD_ID, "textures/props/" + texture + ".png"));

        return form;
    }

    /** @return the form of the weapon, or null when there are no hands to put it into */
    public static ModelForm arm(ModelForm form, ModelInstance model, Weapon weapon, int color)
    {
        if (weapon == Weapon.FISTS) return null;

        boolean own = CrowdModels.hasOwnBones(form.model.get());
        String hand = weapon == Weapon.BOW ? own ? "left_arm_item" : getHand(model.getItemsOff()) : own ? "right_arm_item" : getHand(model.getItemsMain());

        if (hand == null) return null;

        ModelForm held = create("weapons", weapon.id, weapon == Weapon.STAFF ? "staff_" + FightForm.COLORS[color] : weapon.id);
        BodyPart part = attach(form, held, hand);

        if (!own && (weapon == Weapon.PISTOL || weapon == Weapon.RIFLE))
        {
            /* Nobody turns the hand of other models, so guns go along the arm */
            part.transform.get().rotate.x = (float) Math.PI / 2F;
        }

        if (weapon == Weapon.SWORD)
        {
            ModelForm shield = create("weapons", "shield", "shield_" + FightForm.COLORS[color]);

            /* On the outside of the forearm. Parts are turned around, compared to the model */
            if (own) attach(form, shield, "left_elbow").transform.get().translate.set(2.4F / 16F, -3.5F / 16F, 0F);
            else if (getHand(model.getItemsOff()) != null) attach(form, shield, getHand(model.getItemsOff()));
        }

        return held;
    }

    private static String getHand(List<ArmorSlot> slots)
    {
        return slots.isEmpty() ? null : slots.get(0).group;
    }

    /** The bone things are held at, or null when there is none. */
    static String getRightHand(ModelForm form, ModelInstance model)
    {
        return CrowdModels.isOwn(form.model.get()) ? "right_arm_item" : getHand(model.getItemsMain());
    }

    static BodyPart attach(ModelForm form, ModelForm child, String bone)
    {
        BodyPart part = new BodyPart("");

        part.setForm(child);
        part.bone.set(bone);
        form.parts.addBodyPart(part);

        return part;
    }

    /** @param drawn from 0 to 1 */
    public static void drawBow(ModelForm bow, float drawn, boolean arrow)
    {
        float back = DRAW * drawn;
        float angle = (float) Math.atan2(back, STRING);
        float length = (float) Math.hypot(back, STRING) / STRING;
        PoseTransform up = bow.pose.get().getOrCreate("string_up");
        PoseTransform down = bow.pose.get().getOrCreate("string_down");
        PoseTransform nock = bow.pose.get().getOrCreate("arrow");

        up.rotate.x = -angle;
        up.scale.y = length;
        down.rotate.x = angle;
        down.scale.y = length;
        nock.translate.z = back;
        nock.visible = arrow;
    }
}
