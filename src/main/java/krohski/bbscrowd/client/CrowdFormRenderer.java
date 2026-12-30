package krohski.bbscrowd.client;

import com.mojang.blaze3d.systems.RenderSystem;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdTimeline;
import krohski.bbscrowd.sim.Ground;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.client.renderer.ModelBlockEntityRenderer;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.film.replays.tracks.TrackBehaviours;
import mchorse.bbs_mod.film.replays.tracks.TrackContext;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.ITickable;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.renderers.FormRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.film.controller.FilmEditorController;
import mchorse.bbs_mod.ui.framework.UIBaseMenu;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.UIScreen;
import mchorse.bbs_mod.utils.MathUtils;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the crowd.
 *
 * <p>In a film the crowd belongs to the world and to the film's clock: the simulation is asked for
 * the tick on screen. Anywhere else (the form editor, a model block, a body part) it just keeps
 * running on a flat floor.</p>
 */
public class CrowdFormRenderer extends FormRenderer<CrowdForm> implements ITickable
{
    private static final String[] VILLAGERS = {"none", "farmer", "librarian", "mason", "shepherd", "fletcher"};

    private final CrowdTimeline timeline = new CrowdTimeline();
    private final List<CrowdBody> bodies = new ArrayList<>();
    private final FormRenderingContext npcContext = new FormRenderingContext();
    private int revision = -1;
    private int bodySeed;

    /* The film this crowd is in */
    private BaseFilmController controller;
    private Replay replay;
    private IEntity actor;
    private Form probe;
    private WorldGround ground;
    private boolean flat;

    /* The clock when there is no film */
    private int age;
    private long clock = Long.MIN_VALUE;
    private int liveKey;

    private CrowdInput guides;

    public CrowdFormRenderer(CrowdForm form)
    {
        super(form);
    }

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

    /** Something in the film has changed, so the crowd may have to go elsewhere. */
    public void invalidate()
    {
        this.timeline.reset();
        this.probe = null;

        for (CrowdBody body : this.bodies)
        {
            body.reset();
        }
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
     * What the crowd is told at given tick, read off a spare copy of the form: the one that is drawn
     * only knows about the current moment, and the simulation goes through all the ones before it.
     */
    private CrowdInput readFilm(int tick)
    {
        if (this.probe == null)
        {
            this.probe = FormUtils.copy(this.replay.form.get());
        }

        if (!(this.probe instanceof CrowdForm crowd))
        {
            return new CrowdInput();
        }

        TrackBehaviours.clearOverrides(crowd);
        this.replay.properties.apply(TrackContext.frame(crowd, 0F, null), tick, 1F);

        double x = this.replay.keyframes.x.interpolate(tick);
        double y = this.replay.keyframes.y.interpolate(tick);
        double z = this.replay.keyframes.z.interpolate(tick);
        float yaw = this.replay.keyframes.bodyYaw.interpolate(tick).floatValue();
        Matrix4f frame = new Matrix4f()
            .rotateY(MathUtils.toRad(-yaw))
            .mul(FormUtilsClient.getRenderer(crowd).createTransform().createMatrix());

        return CrowdInputs.read(crowd, frame, x, y, z);
    }

    private Ground getGround()
    {
        if (this.flat == this.form.ground.get())
        {
            this.flat = !this.form.ground.get();
            this.timeline.reset();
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

    /* Drawing */

    @Override
    protected void renderInUI(UIContext context, int x1, int y1, int x2, int y2)
    {
        Form form = null;

        for (CrowdVariant variant : this.form.variants.getAllTyped())
        {
            if (variant.getForm() != null)
            {
                form = variant.getForm();

                break;
            }
        }

        FormUtilsClient.renderPreview(form == null ? CrowdFormRenderer.createVillager(0) : form, context, x1, y1, x2, y2);
    }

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

        int tick = Math.max(0, this.replay.getTick(this.controller.getTick()));
        float between = transition;
        Ground ground = this.getGround();

        if (between > 0F)
        {
            this.timeline.seek(tick + 1, this::readFilm, ground);
        }
        else if (this.timeline.getTick() != tick + 1)
        {
            this.timeline.seek(tick, this::readFilm, ground);
            between = 1F;
        }

        double x = Lerps.lerp(this.actor.getPrevX(), this.actor.getX(), transition);
        double y = Lerps.lerp(this.actor.getPrevY(), this.actor.getY(), transition);
        double z = Lerps.lerp(this.actor.getPrevZ(), this.actor.getZ(), transition);

        /* Out of the form's own frame, to where the axes are the world's */
        context.stack.push();
        MatrixStackUtils.multiply(context.stack, place.invert());

        this.renderCrowd(context, tick, between, x, y, z, true);

        if (this.areGuidesVisible(context) && !context.isPicking())
        {
            CrowdGuides.renderPaths(context.stack, this.readFilm(tick), x, y, z);
        }

        context.stack.pop();
    }

    private void renderLive(FormRenderingContext context)
    {
        long clock = context.modelRenderer ? context.modelRendererTick : this.age;
        int key = this.form.seed.get() * 31 + this.form.behavior.get();
        long steps = this.clock == Long.MIN_VALUE ? 1 : clock - this.clock;

        if (this.liveKey != key)
        {
            this.liveKey = key;
            this.timeline.reset();
            this.bodies.clear();
        }

        if (steps < 0 || steps > 20 || this.timeline.getTick() < 0)
        {
            steps = 1;
        }

        if (steps > 0 || this.guides == null)
        {
            this.guides = CrowdInputs.read(this.form, new Matrix4f(), 0D, 0D, 0D);

            for (int i = 0; i < steps; i++)
            {
                this.timeline.advance(this.guides, Ground.FLAT);
            }
        }

        this.clock = clock;
        this.renderCrowd(context, Math.max(0, this.timeline.getTick() - 1), context.getTransition(), 0D, 0D, 0D, false);

        if (this.areGuidesVisible(context) && !context.isPicking())
        {
            CrowdGuides.renderPaths(context.stack, this.guides, 0D, 0D, 0D);
        }
    }

    private void renderCrowd(FormRenderingContext context, int tick, float between, double originX, double originY, double originZ, boolean film)
    {
        List<CrowdAgent> agents = this.timeline.getAgents();
        MatrixStack stack = context.stack;
        World world = context.entity == null ? null : context.entity.getWorld();
        boolean shadowPass = BBSRendering.isIrisShadowPass();
        boolean shadows = film && this.form.shadows.get() && !shadowPass && !context.isPicking() && !this.replay.relative.get();
        boolean cull = !shadowPass && !context.ui && !(film && this.replay.relative.get());
        float variation = this.form.sizeVariation.get();
        float speed = this.form.animationSpeed.get();
        double distance = film ? this.form.renderDistance.get() : Double.MAX_VALUE;

        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        float marginX = 2.5F * Math.abs(projection.m00());
        float marginY = 2.5F * Math.abs(projection.m11());
        boolean perspective = projection.m23() != 0F;
        Vector3f center = new Vector3f();
        Vector4f clip = new Vector4f();

        projection.mul(RenderSystem.getModelViewMatrix());

        if (context.isPicking())
        {
            CrowdGuides.beginPicking();
        }
        else
        {
            this.updateBodies(agents.size());
            this.npcContext.camera(context.camera);
        }

        for (int i = 0; i < agents.size(); i++)
        {
            CrowdAgent agent = agents.get(i);
            double x = Lerps.lerp(agent.prevX, agent.x, between);
            double y = Lerps.lerp(agent.prevY, agent.y, between);
            double z = Lerps.lerp(agent.prevZ, agent.z, between);

            stack.push();
            stack.translate(x - originX, y - originY, z - originZ);

            if (cull)
            {
                stack.peek().getPositionMatrix().transformPosition(center.set(0F, 1F, 0F));
                projection.transform(clip.set(center, 1F));

                boolean out = perspective && (clip.w < -2.5F || Math.abs(clip.x) > clip.w + marginX || Math.abs(clip.y) > clip.w + marginY);

                if (out || center.length() > distance)
                {
                    stack.pop();

                    continue;
                }
            }

            float yaw = Lerps.lerp(agent.prevYaw, agent.yaw, between);

            if (context.isPicking())
            {
                CrowdGuides.pickBox(stack, -0.3F, 0F, -0.3F, 0.3F, 1.8F, 0.3F);
                stack.pop();

                continue;
            }

            CrowdBody body = this.bodies.get(i);
            float scale = body.getScale(variation);
            int light = context.light;

            if (film)
            {
                light = this.getLight(world, x, y, z);
            }

            if (shadows)
            {
                VertexConsumerProvider consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();

                ModelBlockEntityRenderer.renderShadow(consumers, stack, between, x, y, z, 0F, 0F, 0F, 0.45F * scale, 1F);
            }

            body.update(agent, this.timeline.getLog(i), tick, speed, world);
            body.place(x, y, z, yaw, Lerps.lerp(agent.prevHeadYaw, agent.headYaw, between), Lerps.lerp(agent.prevHeadPitch, agent.headPitch, between));

            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            stack.scale(scale, scale, scale);

            this.npcContext.set(context.type, body.entity, stack, light, context.overlay, context.getTransition()).color(context.color);
            this.npcContext.ui = context.ui;
            this.npcContext.modelRenderer = context.modelRenderer;
            this.npcContext.modelRendererTick = context.modelRendererTick;

            FormUtilsClient.render(body.form, this.npcContext);

            stack.pop();
        }

        if (context.isPicking())
        {
            CrowdGuides.endPicking(() -> this.setupPicking(context));
        }
    }

    private int getLight(World world, double x, double y, double z)
    {
        BlockPos pos = BlockPos.ofFloored(x, y + 0.5D, z);
        int block = world.getLightLevel(LightType.BLOCK, pos);
        int sky = world.getLightLevel(LightType.SKY, pos);
        float glow = 1F - MathUtils.clamp(this.form.lighting.get(), 0F, 1F);
        int light = LightmapTextureManager.pack(block, sky);
        int u = (int) Lerps.lerp(light & 0xffff, LightmapTextureManager.MAX_BLOCK_LIGHT_COORDINATE, glow);

        return u | (light >> 16 & 0xffff) << 16;
    }

    void setupPicking(FormRenderingContext context)
    {
        CrowdGuides.setPicker((program) -> this.setupTarget(context, program));
    }

    /* Looks */

    private void updateBodies(int count)
    {
        if (this.revision != this.form.variants.getRevision() || this.bodySeed != this.form.seed.get())
        {
            this.revision = this.form.variants.getRevision();
            this.bodySeed = this.form.seed.get();
            this.bodies.clear();
        }

        while (this.bodies.size() < count)
        {
            this.bodies.add(this.createBody(this.bodies.size()));
        }
    }

    private CrowdBody createBody(int index)
    {
        long seed = CrowdAgent.mix(this.bodySeed * 0x5851F42D4C957F2DL + index * 0x14057B7EF767814FL + 77L);
        int total = 0;

        for (CrowdVariant variant : this.form.variants.getAllTyped())
        {
            if (variant.getForm() != null) total += variant.weight.get();
        }

        if (total > 0)
        {
            int at = (int) Math.floorMod(seed, (long) total);

            for (CrowdVariant variant : this.form.variants.getAllTyped())
            {
                if (variant.getForm() == null) continue;

                at -= variant.weight.get();

                if (at < 0)
                {
                    return new CrowdBody(variant, FormUtils.copy(variant.getForm()), index, seed);
                }
            }
        }

        return new CrowdBody(null, createVillager((int) Math.floorMod(seed, (long) VILLAGERS.length)), index, seed);
    }

    /** Someone to look at until there are models. */
    private static Form createVillager(int index)
    {
        MobForm form = new MobForm();

        form.mobID.set("minecraft:villager");
        form.mobNBT.set("{VillagerData:{profession:\"minecraft:" + VILLAGERS[index] + "\",level:2,type:\"minecraft:plains\"}}");

        return form;
    }

    /* Guides */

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
