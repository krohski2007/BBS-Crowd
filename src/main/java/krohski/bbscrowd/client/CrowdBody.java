package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.ModeLog;
import krohski.bbscrowd.sim.Place;
import krohski.bbscrowd.sim.Residents;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.animation.ActionPlayback;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.cubic.animation.Animator;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import net.minecraft.world.World;

import java.lang.reflect.Field;

/**
 * The looks of one NPC: its copy of a form, and the state of its animation.
 *
 * <p>BBS's animations go forward only, so after a jump in time they are played again from when the
 * NPC started doing what it does. The animator is always fed the same made up steps instead of
 * the real way, which makes it end up in the same pose no matter how the tick was reached.</p>
 */
public class CrowdBody
{
    /** How much of the past is played again at most, in ticks */
    private static final int REPLAY_LIMIT = 400;

    /** Animations have to hold their last pose, but BBS fades them out; there is no other way to tell it */
    private static final Field DURATION = findDuration();

    public final Form form;
    public final FormFader fader;
    public StubEntity entity;
    /** What it fights with, or null when it doesn't */
    public final Weapon weapon;
    /** The form of that, once it's in its hands */
    private ModelForm held;
    private boolean armed;
    /** The colour of its side, or -1 when it doesn't get to show its weapon */
    public int color;
    /** How big it is compared to a person */
    public float stature = 1F;

    private final CrowdVariant variant;
    private final int index;
    /** Which one of those who had this place in the crowd it is */
    public final int generation;
    private final boolean inStep;
    private final float tempo;
    private final float size;
    private final int character;

    private ModelInstance model;
    private float animationSpeed;
    /** What the current actions were made from */
    private int take;
    private float pace;


    /** What it carries, and its umbrella */
    private Carried.Item item;
    private double itemLook;
    private boolean hasUmbrella;
    private Carried carried;
    private Carried umbrella;
    private Carried bag;

    /** Something in its hand that it hands over, and only then it can be seen */
    public ModelForm gift;
    /** What a keeper wipes the counter with, and the tray and the single mug of a waiter */
    public ModelForm rag;
    public ModelForm tray;
    public ModelForm mug;
    private int bought;

    private int tick = -1;
    private CrowdMode mode;
    private double way;

    public CrowdBody(CrowdVariant variant, Form form, int index, int generation, long seed, boolean inStep)
    {
        this(variant, form, index, generation, seed, inStep, null);
    }

    public CrowdBody(CrowdVariant variant, Form form, int index, int generation, long seed, boolean inStep, Weapon weapon)
    {
        this.weapon = weapon;
        this.fader = new FormFader(form);
        this.generation = generation;
        this.inStep = inStep;
        this.variant = variant;
        this.form = form;
        this.index = index;
        this.tempo = inStep ? 1F : 1F + (random(seed, 1) - 0.5F) * 0.16F;
        this.size = random(seed, 2) * 2F - 1F;
        this.character = inStep ? 0 : (int) (random(seed, 3) * 1000F);
        this.entity = new StubEntity();
        this.entity.setForm(form);
    }

    /**
     * @param item what it carries, or null
     * @param umbrella whether there is one for when it rains
     */
    public void carry(Carried.Item item, boolean umbrella, double look)
    {
        this.item = item;
        this.itemLook = look;
        this.hasUmbrella = umbrella;
    }

    /** Get the arms to where they have to be for what they carry. */
    public void hold(CrowdMode mode, float time, boolean films, float cover)
    {
        if (this.model == null || !(this.form instanceof ModelForm holder)) return;

        if (this.item != null)
        {
            this.carried = Carried.create(holder, this.model, this.item, this.itemLook);
            this.item = null;
        }

        /* Most of the time it doesn't rain, so there is no need for one yet */
        if (cover > 0F && this.hasUmbrella && this.umbrella == null)
        {
            this.umbrella = Carried.create(holder, this.model, Carried.Item.UMBRELLA, this.itemLook * 7.31D % 1D);
            this.hasUmbrella = this.umbrella != null;
        }

        if (this.bag != null && this.bought != 0)
        {
            this.bag.update(mode, time, false, 0F);
            this.bag.show(cover <= 0F);
        }

        /* One hand is all there is: the umbrella comes first */
        if (this.carried != null) this.carried.update(mode, time, films, 0F);
        if (this.umbrella != null && (cover > 0F || this.carried == null)) this.umbrella.update(mode, time, false, cover);
        if (this.umbrella != null && cover <= 0F) this.umbrella.hide();
        if (this.carried != null) this.carried.show(cover <= 0F);
    }

    /** What comes and goes with what it does: the goods in the hands of those who sell, and of those who have paid. */
    public void trade(CrowdAgent agent, float time)
    {
        if (this.gift != null)
        {
            float since = time - agent.modeStart;
            boolean there = agent.mode == CrowdMode.OFFER && since > 11F && since < Residents.HANDED || agent.mode == CrowdMode.POUR && since > 4F;

            show(this.gift, there);
        }

        if (this.rag != null) show(this.rag, agent.mode == CrowdMode.WIPE);
        if (this.tray != null) this.fillTray(agent, time - agent.modeStart);

        if (agent.bought == this.bought) return;

        /* One pair of hands is enough for what it had with it */
        this.bought = agent.bought;

        if (agent.bought == 0)
        {
            if (this.bag != null) this.bag.hide();

            return;
        }

        if (this.carried != null || this.item != null || this.model == null || !(this.form instanceof ModelForm holder)) return;
        if (this.bag == null) this.bag = Carried.create(holder, this.model, getGoods(agent.bought), 0D);
        if (this.bag != null) this.bag.show(false);
    }

    private static void show(ModelForm form, boolean there)
    {
        if (form.visible.get() != there) form.visible.set(there);
    }

    /** Mug after mug goes onto the tray at the counter, and from there onto the table. */
    private void fillTray(CrowdAgent agent, float since)
    {
        boolean loads = agent.mode == CrowdMode.LOAD;
        boolean serves = agent.mode == CrowdMode.SERVE;
        boolean flat = agent.mode == CrowdMode.TRAY || loads || serves;
        boolean there = flat || agent.mode == CrowdMode.TRAY_IDLE || agent.mode == CrowdMode.TRAY_EMPTY || agent.mode == CrowdMode.TAKE_ORDER || agent.mode == CrowdMode.WALK;
        boolean held = false;

        show(this.tray, there);

        for (int i = 0; i < 4; i++)
        {
            float taken = since - Residents.FIRST_MUG - i * Residents.NEXT_MUG;
            boolean on = loads ? taken >= 2F : serves ? taken < -1F : agent.mode == CrowdMode.TRAY;

            this.tray.pose.get().getOrCreate("mug_" + (i + 1)).visible = on;
            held |= (loads || serves) && taken >= (loads ? -2F : -1F) && taken < (loads ? 2F : 3F);
        }

        show(this.mug, held);
    }

    static Carried.Item getGoods(int bought)
    {
        int goods = bought & 15;

        return bought >> 4 == Place.BAR + 1 ? Carried.Item.TANKARD : goods <= 3 ? Carried.Item.BASKET : Carried.Item.PARCEL;
    }

    private static Field findDuration()
    {
        try
        {
            Field field = ActionPlayback.class.getDeclaredField("duration");

            field.setAccessible(true);

            return field;
        }
        catch (ReflectiveOperationException | RuntimeException e)
        {
            return null;
        }
    }

    private static float random(long seed, int index)
    {
        return (CrowdAgent.mix(seed + index * 0x9E3779B97F4A7C15L) >>> 40) / (float) (1 << 24);
    }

    public float getScale(float variation)
    {
        return Math.max(0.01F, this.stature * (1F + this.size * variation) * (this.variant == null ? 1F : this.variant.scale.get()));
    }

    /** The past isn't what it was, so the animation has to be played again. */
    public void reset()
    {
        this.tick = -1;
    }

    /** Get the animation to given tick. */
    public void update(CrowdAgent agent, ModeLog log, int tick, float animationSpeed, World world)
    {
        this.entity.setWorld(world);

        if (this.updateModel(animationSpeed))
        {
            this.tick = -1;
        }

        if (tick == this.tick)
        {
            return;
        }

        int entry = log.find(tick);

        if (this.tick >= 0 && tick == this.tick + 1)
        {
            this.step(agent, log, entry, tick, world);
        }
        else
        {
            int start = log.findStart(entry);
            int from = Math.max(Math.max(log.getTick(start), agent.born), tick - REPLAY_LIMIT);

            if (FormUtilsClient.getRenderer(this.form) instanceof ModelFormRenderer renderer)
            {
                renderer.resetAnimator();
            }

            this.mode = null;
            this.way = 0D;

            if (start == 0 && !this.inStep)
            {
                /* Everyone starts at the same moment, but they shouldn't breathe in sync */
                from -= Math.floorMod(this.index * 37, 80);
            }

            for (int i = from; i <= tick; i++)
            {
                this.step(agent, log, log.find(i), i, world);
            }
        }

        this.tick = tick;
    }

    /** Look up the animations when the model is there; returns whether anything about them changed. */
    private boolean updateModel(float animationSpeed)
    {
        if (!(this.form instanceof ModelForm))
        {
            boolean changed = this.animationSpeed != animationSpeed;

            this.animationSpeed = animationSpeed;

            return changed;
        }

        ModelInstance model = ModelFormRenderer.getModel((ModelForm) this.form);

        if (model == this.model && this.animationSpeed == animationSpeed)
        {
            return false;
        }

        boolean changed = model != this.model;

        this.model = model;
        this.animationSpeed = animationSpeed;

        if (model != null && !this.armed && this.weapon != null && this.color >= 0)
        {
            this.armed = true;
            this.held = Weapons.arm((ModelForm) this.form, model, this.weapon, this.color);
        }

        if (model != null && this.mode != null && !changed)
        {
            /* Only the pace is different: go on from the current pose */
            this.applyActions();
        }

        return changed;
    }

    private void step(CrowdAgent agent, ModeLog log, int entry, int tick, World world)
    {
        CrowdMode mode = log.getMode(entry);
        boolean procedural = !(this.form instanceof ModelForm) || this.model == null || this.model.isProcedural();

        if (mode != this.mode)
        {
            if (mode.moving && (this.mode == null || !this.mode.moving))
            {
                /* A fresh walk always starts with the same leg */
                this.entity = new StubEntity(world);
                this.entity.setForm(this.form);
            }

            this.mode = mode;
            this.take = this.getTake(log, entry, mode);
            this.pace = this.getPace(log.getStride(entry), mode);
            this.applyActions();
        }
        else if (mode.moving && this.pace != this.getPace(log.getStride(entry), mode))
        {
            this.pace = this.getPace(log.getStride(entry), mode);
            this.applyActions();
        }

        double last = this.way;

        if (mode.moving)
        {
            this.way += Math.max(0.03D, log.getStride(entry) * (procedural ? Math.max(0.05F, this.animationSpeed) : 1F));
        }

        this.entity.setPosition(this.way, 0D, 0D);
        this.entity.setPrevX(last);
        this.entity.setPrevY(0D);
        this.entity.setPrevZ(0D);
        this.entity.setSprinting(mode == CrowdMode.RUN || mode == CrowdMode.PANIC || mode == CrowdMode.CHARGE);
        this.entity.setBodyYaw(agent.yaw);
        this.entity.setYaw(agent.yaw);
        this.entity.setHeadYaw(agent.headYaw);
        this.entity.setPitch(agent.headPitch);

        if (procedural && (mode == CrowdMode.TALK || mode == CrowdMode.REACT || mode == CrowdMode.STROLL) && Math.floorMod(tick + this.index * 5, 16) == 0 && (CrowdAgent.mix(tick * 31L + this.index) & 3L) != 0L)
        {
            /* No animations to talk with, so it talks with its hands */
            this.entity.swingArm();
        }
        else if (procedural && (mode == CrowdMode.ATTACK && tick == log.getTick(entry) + 1 || mode == CrowdMode.FIRE && tick % 5 == 0 || mode == CrowdMode.SHOOT && tick == log.getTick(entry) + 15))
        {
            this.entity.swingArm();
        }

        this.entity.update();
        FormUtilsClient.getRenderer(this.form);
        this.form.update(this.entity);

        if (mode.once) this.hold();
    }

    /** Stay in the last pose when the animation is over. */
    private void hold()
    {
        if (DURATION == null || !(FormUtilsClient.getRenderer(this.form) instanceof ModelFormRenderer renderer) || !(renderer.getAnimator() instanceof Animator animator) || animator.idle == null) return;

        try
        {
            DURATION.setInt(animator.idle, Integer.MAX_VALUE);
        }
        catch (IllegalAccessException e)
        {}
    }

    /** What it holds, when that's one of the addon's weapons. */
    public ModelForm getHeld()
    {
        return this.held;
    }

    /** Whether it can do that, or has to be laid down by hand. */
    public boolean hasAnimation(CrowdMode mode)
    {
        return this.form instanceof ModelForm form && this.model != null && !this.model.isProcedural() && CrowdAnimations.has(this.getTemplate(form), this.variant, this.model.getAnimations(), mode, this.weapon == null ? null : this.weapon.style);
    }

    /** Everyone has a way to walk and stand of their own, but talks and reacts differently every time. */
    private int getTake(ModeLog log, int entry, CrowdMode mode)
    {
        if (log.getTake(entry) >= 0)
        {
            return log.getTake(entry);
        }

        if (mode != CrowdMode.TALK && mode != CrowdMode.REACT)
        {
            return this.character;
        }

        while (entry > 0 && log.getMode(entry - 1) == mode) entry -= 1;

        return (int) (CrowdAgent.mix(log.getTick(entry) * 31L + this.index * 7919L + this.character) >>> 40);
    }

    /** How fast to move the legs so that the feet don't slide; only known for this mod's own models. */
    private float getPace(float stride, CrowdMode mode)
    {
        if (mode.once || mode == CrowdMode.FIRE)
        {
            /* In time with what happens */
            return 1F;
        }

        if (!mode.moving || stride <= 0F || !(this.form instanceof ModelForm form) || !CrowdModels.hasOwnBones(form.model.get()))
        {
            return this.tempo;
        }

        float speed = stride * 20F / CrowdModels.getSpeed(mode) / this.stature;

        return Math.round(Math.max(this.stature > 1.5F ? 0.3F : 0.55F, Math.min(1.7F, speed)) * 20F) / 20F;
    }

    private void applyActions()
    {
        if (this.model != null && this.form instanceof ModelForm modelForm)
        {
            modelForm.actions.set(CrowdAnimations.create(this.getTemplate(modelForm), this.variant, this.model, this.mode, this.weapon == null ? null : this.weapon.style, this.take, this.animationSpeed * this.pace));
        }
    }

    /**
     * The same animations as in the crowd, for a replay that goes on without one.
     *
     * @return null when it isn't a model with animations of its own
     */
    public ActionsConfig createActions(ModeLog log, int entry, float animationSpeed)
    {
        this.updateModel(animationSpeed);

        if (this.model == null || this.model.isProcedural() || !(this.form instanceof ModelForm form)) return null;

        CrowdMode mode = log.getMode(entry);
        String style = this.weapon == null ? null : this.weapon.style;
        /* What it does when it's moved, or left alone, after somebody has changed its keyframes */
        CrowdMode other = mode.moving ? this.weapon == null ? CrowdMode.IDLE : CrowdMode.READY : this.weapon == null ? CrowdMode.WALK : CrowdMode.STEP;
        ActionsConfig actions = CrowdAnimations.create(this.getTemplate(form), this.variant, this.model, mode, style, this.getTake(log, entry, mode), animationSpeed * this.getPace(log.getStride(entry), mode));
        ActionsConfig rest = CrowdAnimations.create(this.getTemplate(form), this.variant, this.model, other, style, this.character, animationSpeed);

        for (String key : mode.moving ? new String[] {"idle"} : new String[] {"running", "sprinting"})
        {
            if (rest.actions.get(key) != null) actions.actions.put(key, rest.actions.get(key));
        }

        if (mode == CrowdMode.FALL)
        {
            /* Without this it would stand up for a moment when it's over */
            actions.actions.get("idle").fade = 0F;
        }

        return actions;
    }

    /** The actions of the form itself are overwritten, so the untouched ones are read off the template. */
    private ModelForm getTemplate(ModelForm form)
    {
        return this.variant != null && this.variant.getForm() instanceof ModelForm template ? template : form;
    }

    /** Put the entity where the NPC is, for everything that asks it while drawing. */
    public void place(double x, double y, double z, float yaw, float headYaw, float pitch)
    {
        this.entity.setPosition(x, y, z);
        this.entity.setPrevX(x);
        this.entity.setPrevY(y);
        this.entity.setPrevZ(z);
        this.entity.setBodyYaw(yaw);
        this.entity.setPrevBodyYaw(yaw);
        this.entity.setYaw(yaw);
        this.entity.setPrevYaw(yaw);
        this.entity.setHeadYaw(headYaw);
        this.entity.setPrevHeadYaw(headYaw);
        this.entity.setPitch(pitch);
        this.entity.setPrevPitch(pitch);
    }
}
