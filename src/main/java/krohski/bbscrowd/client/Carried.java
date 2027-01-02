package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdMode;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import org.joml.Vector3f;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Something someone carries around. The arm that holds it is taken out of the animation, as much as
 * it has to be, and everything else goes on moving.
 */
public class Carried
{
    /** What there is, with how it's held: forward, inward, away from the body, and how far the elbow bends, in degrees. */
    public enum Item
    {
        PHONE("phone", 26F, 16F, 2F, 92F, 1F, true, "phone_black", "phone_white", "phone_red"),
        COFFEE("coffee", 14F, 8F, 4F, 78F, 1F, true, "coffee"),
        HANDBAG("handbag", 0F, 0F, 7F, 6F, 0.72F, false, "handbag_brown", "handbag_red", "handbag_black", "handbag_teal"),
        SHOPPING("shopping", 0F, 0F, 8F, 4F, 0.72F, false, "shopping_white", "shopping_brown", "shopping_teal", "shopping_yellow"),
        BRIEFCASE("briefcase", 0F, 0F, 6F, 4F, 0.72F, false, "briefcase_brown", "briefcase_black"),
        TORCH("torch", 42F, -6F, 8F, 52F, 1F, true, "torch"),
        BASKET("basket", 6F, 6F, 8F, 74F, 1F, true, "basket"),
        /* What they get at a stall or a bar */
        TANKARD("tankard", 20F, 10F, 4F, 78F, 1F, true, "tankard"),
        PARCEL("parcel", 16F, 14F, 4F, 82F, 1F, true, "parcel"),
        UMBRELLA("umbrella", 30F, 12F, 4F, 78F, 1F, true, "umbrella_black", "umbrella_red", "umbrella_blue", "umbrella_teal", "umbrella_yellow", "umbrella_white");

        public final String id;
        private final float raise;
        private final float in;
        private final float out;
        private final float bend;
        /** How much of the swing is taken away */
        private final float hold;
        /** Needs a hand of its own, so it's in the way of everything else that hand does */
        private final boolean raised;
        private final List<String> textures;

        Item(String id, float raise, float in, float out, float bend, float hold, boolean raised, String... textures)
        {
            this.id = id;
            this.raise = raise;
            this.in = in;
            this.out = out;
            this.bend = bend;
            this.hold = hold;
            this.raised = raised;
            this.textures = List.of(textures);
        }
    }

    /* What the bones are called, without underscores */
    private static final String[] ARMS = {"rightarm", "armright", "rightupperarm", "upperrightarm", "rarm"};
    private static final String[] ELBOWS = {"rightelbow", "lowrightarm", "rightlowarm", "lowerrightarm", "rightlowerarm", "rightforearm", "elbowright"};
    private static final String[] HEADS = {"head"};

    private static final Item[] MODERN = {Item.PHONE, Item.PHONE, Item.PHONE, Item.COFFEE, Item.COFFEE, Item.HANDBAG, Item.HANDBAG, Item.SHOPPING, Item.SHOPPING, Item.BRIEFCASE};
    private static final Item[] OLD = {Item.BASKET, Item.BASKET, Item.BASKET, Item.TORCH, Item.HANDBAG};

    public final Item item;
    private final ModelForm held;
    private final ModelForm holder;
    private final BodyPart part;

    private String arm;
    private String elbow;
    private String head;
    /** How the arm was before there was something to carry */
    private final Vector3f rest = new Vector3f();

    /** How much of the pose there is, from 0 to 1 */
    private float amount;
    private float last = Float.NaN;

    private Carried(Item item, ModelForm holder, ModelForm held, BodyPart part)
    {
        this.item = item;
        this.holder = holder;
        this.held = held;
        this.part = part;
    }

    /** @param style 0 for a city of today, 1 for one of long ago */
    public static Item pick(int style, double random)
    {
        Item[] items = style == 0 ? MODERN : OLD;

        return items[Math.min(items.length - 1, (int) (random * items.length))];
    }

    /** @return null when there is no hand to put it into */
    public static Carried create(ModelForm holder, ModelInstance model, Item item, double random)
    {
        String hand = Weapons.getRightHand(holder, model);

        if (hand == null) return null;

        ModelForm held = Weapons.create("items", item.id, item.textures.get(Math.min(item.textures.size() - 1, (int) (random * item.textures.size()))));
        BodyPart part = Weapons.attach(holder, held, hand);

        Carried carried = new Carried(item, holder, held, part);
        Collection<String> bones = model.model == null ? List.of() : model.model.getAllGroupKeys();

        carried.arm = find(bones, ARMS);
        carried.elbow = carried.arm == null ? null : find(bones, ELBOWS);
        carried.head = find(bones, HEADS);

        if (carried.arm != null)
        {
            /* Upright, whatever the arm does */
            part.transform.get().rotate.x = getTilt(item, carried.getRaise(item.raise, item.bend), carried.elbow == null ? 0F : item.bend);
            carried.rest.set(holder.pose.get().getOrCreate(carried.arm).rotate);
        }

        return carried;
    }

    /** The bone goes by one of these names, or there is none. */
    private static String find(Collection<String> bones, String... names)
    {
        for (String name : names)
        {
            for (String bone : bones) if (bone.toLowerCase(Locale.ROOT).replace("_", "").equals(name)) return bone;
        }

        return null;
    }

    /** Without an elbow the whole arm has to do it. */
    private float getRaise(float raise, float bend)
    {
        return this.elbow == null ? raise + bend * 0.62F : raise;
    }

    /** What it's set down for: talking with both hands, clapping, and running for one's life. */
    private boolean isHeld(CrowdMode mode)
    {
        return switch (mode)
        {
            case PANIC, STARTLE, SCARED, BACK_OFF, SURRENDER, BUY -> false;
            case REACT, TALK, STROLL -> this.item != Item.PHONE && this.item != Item.COFFEE || mode == CrowdMode.STROLL && this.item == Item.COFFEE;
            case RUN -> this.item != Item.PHONE;
            default -> true;
        };
    }

    /**
     * @param time the tick, with how far the next one has come
     * @param films holds the phone up to what there is to see
     * @param cover how far the umbrella is up
     */
    public void update(CrowdMode mode, float time, boolean films, float cover)
    {
        boolean umbrella = this.item == Item.UMBRELLA;
        float wanted = umbrella ? cover : this.isHeld(mode) ? 1F : 0F;
        float passed = Math.abs(time - this.last);

        /* Smoothly, unless it's another moment altogether */
        this.amount = umbrella || Float.isNaN(this.last) || passed > 8F ? wanted : this.amount + Math.max(-passed * 0.16F, Math.min(passed * 0.16F, wanted - this.amount));
        this.last = time;

        if (umbrella)
        {
            boolean there = cover > 0.02F;

            if (this.held.visible.get() != there) this.held.visible.set(there);

            PoseTransform canopy = this.held.pose.get().getOrCreate("canopy");
            float open = 0.12F + 0.88F * cover * cover * (3F - 2F * cover);

            canopy.scale.set(open, 1F + (1F - open) * 1.6F, open);
        }
        else if (this.item.raised && this.item != Item.TORCH)
        {
            /* Nobody saves their coffee */
            boolean there = mode != CrowdMode.PANIC && mode != CrowdMode.SURRENDER;

            if (this.held.visible.get() != there) this.held.visible.set(there);
        }

        if (this.arm == null) return;

        boolean up = films && this.item == Item.PHONE;
        float bend = up ? 66F : this.item.bend;
        float raise = this.getRaise(up ? 58F : this.item.raise, bend);
        float smooth = this.amount * this.amount * (3F - 2F * this.amount);
        PoseTransform arm = this.holder.pose.get().getOrCreate(this.arm);

        /* Forward is positive here: BBS turns X and Y around when it reads animations, but not in poses */
        arm.fix = smooth * this.item.hold;
        arm.rotate.set(rad(raise * smooth), rad(this.item.in * smooth), rad(this.item.out * smooth * this.item.hold)).add(this.rest.x * (1F - smooth), this.rest.y * (1F - smooth), this.rest.z * (1F - smooth));

        if (this.elbow != null)
        {
            PoseTransform elbow = this.holder.pose.get().getOrCreate(this.elbow);

            elbow.fix = smooth * this.item.hold;
            elbow.rotate.set(rad(bend * smooth), 0F, 0F);
        }

        this.part.transform.get().rotate.x = getTilt(this.item, raise, this.elbow == null ? 0F : bend, up);

        if (this.item == Item.PHONE && this.head != null) this.holder.pose.get().getOrCreate(this.head).rotate.x = up ? 0F : rad(-24F * smooth);
    }

    public void hide()
    {
        if (this.held.visible.get()) this.held.visible.set(false);
    }

    /** Out of sight as long as the hand has something else to do. */
    public void show(boolean there)
    {
        if (!there) this.hide();
        else if (this.item != Item.UMBRELLA && this.away)
        {
            this.held.visible.set(true);
        }

        this.away = !there;
    }

    private boolean away;

    private static float getTilt(Item item, float raise, float bend)
    {
        return getTilt(item, raise, bend, false);
    }

    /** Against the turn of the arm. The top of a phone leans away from the face, more so when they look down at it. */
    private static float getTilt(Item item, float raise, float bend, boolean up)
    {
        return rad(raise + bend + (item != Item.PHONE ? 0F : up ? 6F : 32F));
    }

    private static float rad(float degrees)
    {
        return (float) Math.toRadians(degrees);
    }
}
