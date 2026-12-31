package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.StageForm;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.Ground;
import krohski.bbscrowd.sim.StageInput;
import krohski.bbscrowd.sim.Timeline;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.film.replays.tracks.TrackBehaviours;
import mchorse.bbs_mod.film.replays.tracks.TrackContext;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.ITickable;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.renderers.FormRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.film.controller.FilmEditorController;
import mchorse.bbs_mod.ui.framework.UIBaseMenu;
import mchorse.bbs_mod.ui.framework.UIScreen;
import mchorse.bbs_mod.utils.MathUtils;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws something that is simulated: a crowd, the traffic, a fight.
 *
 * <p>In a film it belongs to the world and to the film's clock: the simulation is asked for the
 * tick on screen. Anywhere else (the form editor, a model block, a body part) it just keeps running
 * on a flat floor.</p>
 *
 * @param <F> the form with its settings
 * @param <I> what the simulation makes of them
 */
public abstract class StageRenderer <F extends Form & StageForm, I extends StageInput> extends FormRenderer<F> implements ITickable
{
    /** For everyone it consists of, as they are drawn one after another */
    protected final FormRenderingContext npcContext = new FormRenderingContext();

    /** Just this one, for when it keeps to itself */
    private Stage own;

    /* The film it is in */
    private BaseFilmController controller;
    private Replay replay;
    private IEntity actor;
    private Form probe;
    private WorldGround ground;
    private boolean flat;
    protected final Sky sky = new Sky();

    /* The clock when there is no film */
    private int age;
    private long clock = Long.MIN_VALUE;
    private int liveKey;
    private I live;

    public StageRenderer(F form)
    {
        super(form);
    }

    protected abstract Act<I> createAct();

    /** A blank one, in case that the form is of another kind all of a sudden. */
    protected abstract I createInput();

    /** @see CrowdInputs#read */
    protected abstract I readForm(F form, Matrix4f frame, double x, double y, double z);

    /** The preview starts over when this changes. */
    protected abstract int getLiveKey();

    /** Everything about looks and animations has to be done again, as the past isn't what it was. */
    protected abstract void resetBodies();

    protected abstract void clearBodies();

    protected abstract StageFrame createFrame(FormRenderingContext context, boolean film, int tick, float between, double x, double y, double z);

    protected abstract void renderAct(StageFrame frame, Act<?> act);

    protected abstract void renderGuides(MatrixStack stack, I input, double x, double y, double z);

    /* Film */

    public void bind(BaseFilmController controller, Replay replay, IEntity actor)
    {
        if (this.controller != controller || this.replay != replay || this.actor != actor)
        {
            this.controller = controller;
            this.replay = replay;
            this.actor = actor;
            this.invalidate();
        }
    }

    public void unbind(BaseFilmController controller)
    {
        if (this.controller == controller)
        {
            this.controller = null;
            this.replay = null;
            this.actor = null;
            this.ground = null;
            this.invalidate();
        }
    }

    public BaseFilmController getController()
    {
        return this.controller;
    }

    private Stage getOwnStage()
    {
        if (this.own == null) this.own = new Stage(List.of(this));

        return this.own;
    }

    /** Something in the film has changed, so everyone may have to go elsewhere. */
    public void invalidate()
    {
        this.getOwnStage().timeline.reset();
        this.probe = null;
        CrowdFilms.reset(this.controller);
        this.resetBodies();
    }

    private boolean isInFilm(FormRenderingContext context)
    {
        return this.controller != null
            && context.entity == this.actor
            && this.actor.getWorld() != null
            && this.form.getParentForm() == null
            && !this.form.anchor.get().hasTarget();
    }

    /**
     * What it is told at given tick, read off a spare copy of the form: the one that is drawn only
     * knows about the current moment, and the simulation goes through all the ones before it.
     */
    @SuppressWarnings("unchecked")
    private I readFilm(int tick)
    {
        if (this.probe == null)
        {
            this.probe = FormUtils.copy(this.replay.form.get());
        }

        if (this.probe == null || this.probe.getClass() != this.form.getClass())
        {
            return this.createInput();
        }

        F form = (F) this.probe;

        TrackBehaviours.clearOverrides(form);
        this.replay.properties.apply(TrackContext.frame(form, 0F, null), tick, 1F);

        double x = this.replay.keyframes.x.interpolate(tick);
        double y = this.replay.keyframes.y.interpolate(tick);
        double z = this.replay.keyframes.z.interpolate(tick);
        float yaw = this.replay.keyframes.bodyYaw.interpolate(tick).floatValue();
        Matrix4f frame = new Matrix4f()
            .rotateY(MathUtils.toRad(-yaw))
            .mul(FormUtilsClient.getRenderer(form).createTransform().createMatrix());

        I input;

        try
        {
            CrowdInputs.whereabouts = (id) -> this.getWhereabouts(id, tick);
            input = this.readForm(form, frame, x, y, z);
        }
        finally
        {
            CrowdInputs.whereabouts = (id) -> null;
        }

        if (form.isUnderSky())
        {
            input.rain |= this.sky.isRaining(this.controller.film, tick);
            input.night |= this.sky.isNight(this.controller.film, tick);
        }

        this.complete(input, form, tick);
        this.findDoors(input, form, frame, x, y, z);

        return input;
    }

    /** Doors are a matter of the world, and not only of the form. */
    protected void findDoors(I input, F form, Matrix4f frame, double x, double y, double z)
    {}

    /** Where a replay is at given tick, and where it faces, in degrees. */
    private double[] getWhereabouts(String id, double tick)
    {
        Replay other = this.controller == null ? null : this.controller.film.replays.getById(id);

        if (other == null || !other.enabled.get()) return null;

        return new double[] {other.keyframes.x.interpolate((float) tick), other.keyframes.y.interpolate((float) tick), other.keyframes.z.interpolate((float) tick), other.keyframes.bodyYaw.interpolate((float) tick)};
    }

    protected World getWorld()
    {
        return this.actor == null ? null : this.actor.getWorld();
    }

    /** The areas that go with somebody are drawn around them, wherever they are. */
    private void renderFollowers(MatrixStack stack, double tick, double x, double y, double z)
    {
        for (BodyPart part : this.form.parts.getAllTyped())
        {
            if (!(part.getForm() instanceof CrowdAreaForm area) || area.follow.get().isEmpty()) continue;

            double[] replay = this.getWhereabouts(area.follow.get(), tick);

            if (replay == null || !(FormUtilsClient.getRenderer(area) instanceof CrowdAreaRenderer renderer)) continue;

            stack.push();
            stack.translate(replay[0] - x, replay[1] - y, replay[2] - z);
            MatrixStackUtils.multiply(stack, CrowdInputs.follow(replay, part));
            renderer.renderMarker(stack);
            stack.pop();
        }
    }

    /** What it has to know about the rest of the film: where the ones are that it's all about. */
    protected void complete(I input, F form, int tick)
    {
        Stars.read(this.controller.film, this.replay, form.getStar().get(), tick, input.stars);
    }

    public F getForm()
    {
        return this.form;
    }

    public Replay getReplay()
    {
        return this.replay;
    }

    public IEntity getActor()
    {
        return this.actor;
    }

    /** This one, for a timeline. */
    public Timeline.Member getMember()
    {
        if (this.sky.update(this.actor.getWorld()) && this.form.isUnderSky())
        {
            /* It has always been like that, as far as the simulation is concerned */
            this.getOwnStage().timeline.reset();
            CrowdFilms.reset(this.controller);
            this.resetBodies();
        }

        return new Timeline.Member(this::readFilm, this.getGround());
    }

    protected Ground getGround()
    {
        if (this.flat == this.form.isOnGround())
        {
            this.flat = !this.form.isOnGround();
            this.getOwnStage().timeline.reset();
            CrowdFilms.reset(this.controller);
        }

        if (this.flat)
        {
            return Ground.FLAT;
        }

        World world = this.actor.getWorld();

        if (this.ground == null || this.ground.getWorld() != world)
        {
            this.ground = new WorldGround(world);
        }

        return this.ground;
    }

    protected boolean isRelative()
    {
        return this.replay != null && this.replay.relative.get();
    }

    /** The simulation at the tick the film is at, or null outside of films. */
    public Act<?> getCurrentAct()
    {
        return this.controller == null || this.actor == null || this.actor.getWorld() == null ? null : this.getAct(this.getFilmTick());
    }

    /** Get the film's simulation to given tick. */
    public Act<?> getAct(int tick)
    {
        Stage stage = CrowdFilms.getStage(this);

        if (stage == null) stage = this.getOwnStage();

        stage.seek(tick);

        return stage.getAct(this);
    }

    public int getFilmTick()
    {
        return Math.max(0, this.replay.getTick(this.controller.getTick()));
    }

    /* Drawing */

    @Override
    protected void render3D(FormRenderingContext context)
    {
        if (this.isInFilm(context)) this.renderFilm(context);
        else this.renderLive(context);
    }

    private void renderFilm(FormRenderingContext context)
    {
        float transition = context.getTransition();
        float yaw = Lerps.lerp(this.actor.getPrevBodyYaw(), this.actor.getBodyYaw(), transition);
        Matrix4f place = new Matrix4f()
            .rotateY(MathUtils.toRad(-yaw))
            .mul(this.createEvaluatedTransform(transition).createMatrix());

        if (Math.abs(place.determinant()) < 1.0E-9F)
        {
            return;
        }

        int tick = this.getFilmTick();
        float between = transition;
        Stage stage = CrowdFilms.getStage(this);

        if (stage == null) stage = this.getOwnStage();

        if (between > 0F)
        {
            stage.seek(tick + 1);
        }
        else if (stage.timeline.getTick() != tick + 1)
        {
            stage.seek(tick);
            between = 1F;
        }

        double x = Lerps.lerp(this.actor.getPrevX(), this.actor.getX(), transition);
        double y = Lerps.lerp(this.actor.getPrevY(), this.actor.getY(), transition);
        double z = Lerps.lerp(this.actor.getPrevZ(), this.actor.getZ(), transition);

        /* Out of the form's own frame, to where the axes are the world's */
        context.stack.push();
        MatrixStackUtils.multiply(context.stack, place.invert());

        this.render(context, stage.getAct(this), true, tick, between, x, y, z);

        if (this.areGuidesVisible(context) && !context.isPicking())
        {
            this.renderGuides(context.stack, this.readFilm(tick), x, y, z);
            this.renderFollowers(context.stack, tick + transition, x, y, z);
        }

        context.stack.pop();
    }

    private void renderLive(FormRenderingContext context)
    {
        Stage stage = this.getOwnStage();
        long clock = context.modelRenderer ? context.modelRendererTick : this.age;
        int key = this.getLiveKey();
        long steps = this.clock == Long.MIN_VALUE ? 1 : clock - this.clock;

        if (this.liveKey != key)
        {
            this.liveKey = key;
            stage.timeline.reset();
            this.clearBodies();
        }

        if (steps < 0 || steps > 20 || stage.timeline.getTick() < 0)
        {
            steps = 1;
        }

        if (steps > 0 || this.live == null)
        {
            for (int i = 0; i < steps; i++)
            {
                this.live = this.readForm(this.form, new Matrix4f(), 0D, 0D, 0D);
                stage.timeline.advance(this.live, Ground.FLAT);
            }
        }

        this.clock = clock;
        this.render(context, stage.getAct(this), false, Math.max(0, stage.timeline.getTick() - 1), context.getTransition(), 0D, 0D, 0D);

        if (this.areGuidesVisible(context) && !context.isPicking())
        {
            this.renderGuides(context.stack, this.live, 0D, 0D, 0D);
        }
    }

    private void render(FormRenderingContext context, Act<?> act, boolean film, int tick, float between, double x, double y, double z)
    {
        if (context.isPicking()) CrowdGuides.beginPicking();
        else this.npcContext.camera(context.camera);

        boolean together = film && !context.isPicking() && !context.ui;

        if (together) Batch.begin();

        try
        {
            this.renderAct(this.createFrame(context, film, tick, between, x, y, z), act);
        }
        finally
        {
            if (together) Batch.end();
        }

        if (context.isPicking())
        {
            CrowdGuides.endPicking(() -> CrowdGuides.setPicker((program) -> this.setupTarget(context, program)));
        }
    }

    /** Draw one of those who are in there, where the stack is at. */
    protected void renderOne(StageFrame frame, Form form, IEntity entity, int light, int overlay, int color)
    {
        this.npcContext.set(frame.context.type, entity, frame.stack, light, overlay, frame.context.getTransition()).color(color);
        this.npcContext.ui = frame.context.ui;
        this.npcContext.modelRenderer = frame.context.modelRenderer;
        this.npcContext.modelRendererTick = frame.context.modelRendererTick;

        FormUtilsClient.render(form, this.npcContext);
    }

    protected static int mulAlpha(int color, float alpha)
    {
        return (int) ((color >>> 24) * alpha) << 24 | color & 0xffffff;
    }

    /** Whether the routes and areas can be seen: when they are edited, but never in a video. */
    public boolean areGuidesVisible(FormRenderingContext context)
    {
        if (context.ui || !UIBaseMenu.shouldRenderAxes() || BBSRendering.isIrisShadowPass())
        {
            return false;
        }

        if (context.modelRenderer)
        {
            return true;
        }

        return this.controller instanceof FilmEditorController editor
            && UIScreen.getCurrentMenu() != null
            && !CrowdExport.isExporting(editor.controller.panel)
            && editor.controller.panel.replayEditor.getReplay() == this.replay;
    }

    @Override
    public void tick(IEntity entity)
    {
        this.age += 1;
    }
}
