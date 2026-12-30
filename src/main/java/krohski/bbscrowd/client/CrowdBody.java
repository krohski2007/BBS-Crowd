package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.ModeLog;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.resources.Link;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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

    public final Form form;
    public StubEntity entity;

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

    /** The texture of everyone who is fading, and what was set on the form itself before that */
    private final Map<ModelForm, Link> textures = new IdentityHashMap<>();
    private final Map<ModelForm, Link> worn = new IdentityHashMap<>();
    private final Set<Form> hidden = Collections.newSetFromMap(new IdentityHashMap<>());

    private int tick = -1;
    private CrowdMode mode;
    private double way;

    public CrowdBody(CrowdVariant variant, Form form, int index, int generation, long seed, boolean inStep)
    {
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

    private static float random(long seed, int index)
    {
        return (CrowdAgent.mix(seed + index * 0x9E3779B97F4A7C15L) >>> 40) / (float) (1 << 24);
    }

    public float getScale(float variation)
    {
        return Math.max(0.01F, (1F + this.size * variation) * (this.variant == null ? 1F : this.variant.scale.get()));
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
        this.entity.setSprinting(mode == CrowdMode.RUN || mode == CrowdMode.PANIC);
        this.entity.setBodyYaw(agent.yaw);
        this.entity.setYaw(agent.yaw);
        this.entity.setHeadYaw(agent.headYaw);
        this.entity.setPitch(agent.headPitch);

        if (procedural && (mode == CrowdMode.TALK || mode == CrowdMode.REACT || mode == CrowdMode.STROLL) && Math.floorMod(tick + this.index * 5, 16) == 0 && (CrowdAgent.mix(tick * 31L + this.index) & 3L) != 0L)
        {
            /* No animations to talk with, so it talks with its hands */
            this.entity.swingArm();
        }

        this.entity.update();
        FormUtilsClient.getRenderer(this.form);
        this.form.update(this.entity);
    }

    /** Everyone has a way to walk and stand of their own, but talks and reacts differently every time. */
    private int getTake(ModeLog log, int entry, CrowdMode mode)
    {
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
        if (!mode.moving || stride <= 0F || !(this.form instanceof ModelForm form) || !CrowdModels.isOwn(form.model.get()))
        {
            return this.tempo;
        }

        float speed = stride * 20F / CrowdModels.getSpeed(mode);

        return Math.round(Math.max(0.55F, Math.min(1.7F, speed)) * 20F) / 20F;
    }

    private void applyActions()
    {
        if (this.model != null && this.form instanceof ModelForm modelForm)
        {
            modelForm.actions.set(CrowdAnimations.create(this.getTemplate(modelForm), this.variant, this.model, this.mode, this.take, this.animationSpeed * this.pace));
        }
    }

    /** The actions of the form itself are overwritten, so the untouched ones are read off the template. */
    private ModelForm getTemplate(ModelForm form)
    {
        return this.variant != null && this.variant.getForm() instanceof ModelForm template ? template : form;
    }

    /** Take away as much of it as there is supposed to be missing. */
    public void fade(float fade)
    {
        this.fade(this.form, fade);
    }

    private void fade(Form form, float fade)
    {
        if (form instanceof ModelForm model)
        {
            Link texture = this.textures.get(model);

            if (texture == null && fade < 1F)
            {
                ModelInstance instance = ModelFormRenderer.getModel(model);

                texture = model.texture.get();

                if (texture == null && instance != null) texture = instance.getTexture();
                if (texture == null) return;

                this.textures.put(model, texture);
                this.worn.put(model, model.texture.get());
            }

            if (texture != null)
            {
                Link wanted = fade < 1F ? CrowdDissolve.get(texture, fade) : this.worn.get(model);

                if (!Objects.equals(model.texture.get(), wanted)) model.texture.set(wanted);
                if (fade >= 1F) this.textures.remove(model);
            }
        }
        else if (form != this.form)
        {
            /* Things it holds or wears can't dissolve, so they go halfway through */
            if (fade <= 0.5F && form.visible.get())
            {
                form.visible.set(false);
                this.hidden.add(form);
            }
            else if (fade > 0.5F && this.hidden.remove(form))
            {
                form.visible.set(true);
            }
        }

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() != null) this.fade(part.getForm(), fade);
        }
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
