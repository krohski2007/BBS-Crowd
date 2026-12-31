package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAgent;
import mchorse.bbs_mod.api.client.editor.FilmEditorTool;
import mchorse.bbs_mod.camera.Camera;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.controller.UIFilmController;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.utils.Area;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Intersectiond;
import org.joml.Vector2d;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/** Clicking people out of a crowd: a button in the properties of the replay, and then a click into the viewport. */
public class ExtractTool extends FilmEditorTool
{
    private static final Map<UIFilmPanel, ExtractTool> TOOLS = new WeakHashMap<>();

    private final UIFilmController controller;

    /** The replay someone is going to be taken out of, or null when the tool isn't in use */
    private Replay replay;
    private People.Person hovered;

    public ExtractTool(UIFilmController controller)
    {
        this.controller = controller;
        TOOLS.put(controller.panel, this);
    }

    public static ExtractTool get(UIFilmPanel panel)
    {
        return TOOLS.get(panel);
    }

    private static boolean hasPeople(Replay replay)
    {
        return replay != null && (replay.form.get() instanceof CrowdForm || replay.form.get() instanceof FightForm || replay.form.get() instanceof ChaseForm);
    }

    /** It's there for every replay, but it's of use only for those with people in them. */
    public static UIElement createButton(UIFilmPanel panel, Supplier<Replay> replay)
    {
        UIButton button = new UIButton(CrowdKeys.lang("extract"), (b) ->
        {
            ExtractTool tool = TOOLS.get(panel);

            if (tool != null && hasPeople(replay.get())) tool.start(replay.get(), b.getContext());
        })
        {
            @Override
            public void render(UIContext context)
            {
                this.setEnabled(hasPeople(replay.get()));

                super.render(context);
            }
        };

        button.tooltip(CrowdKeys.lang("extract.tooltip"));

        return button;
    }

    public void start(Replay replay, UIContext context)
    {
        this.replay = replay;
        this.hovered = null;

        if (context != null) context.notifyInfo(CrowdKeys.lang("extract.pick"));
    }

    private StageRenderer<?, ?> getRenderer()
    {
        return this.replay == null ? null : CrowdFilms.find(this.controller.editorController, this.replay);
    }

    /** Whoever is the closest one below the mouse. */
    public People.Person find(int mouseX, int mouseY)
    {
        StageRenderer<?, ?> renderer = this.getRenderer();

        if (!(renderer instanceof People people)) return null;

        Act<?> act = renderer.getCurrentAct();

        if (act == null) return null;

        Area area = this.controller.panel.preview.getViewport();
        Camera camera = this.controller.panel.getCamera();
        Vector3f offset = new Vector3f();
        Vector3d direction = new Vector3d(camera.getMouseRay(mouseX, mouseY, area.x, area.y, area.w, area.h, offset));
        Vector3d origin = new Vector3d(camera.position).add(offset.x, offset.y, offset.z);
        Set<String> takenOut = People.parse(people.getTakenOut().get());
        Vector2d hit = new Vector2d();
        People.Person best = null;
        double distance = Double.MAX_VALUE;

        for (People.Person person : people.getPeople(act))
        {
            CrowdAgent agent = person.agent();

            if (agent.hiddenUntil != 0 || takenOut.contains(People.getKey(person.id(), agent.generation))) continue;

            if (Intersectiond.intersectRayAab(origin, direction, new Vector3d(agent.x - 0.35D, agent.y, agent.z - 0.35D), new Vector3d(agent.x + 0.35D, agent.y + 1.9D, agent.z + 0.35D), hit) && hit.x < distance)
            {
                distance = hit.x;
                best = person;
            }
        }

        return best;
    }

    @Override
    public void updateTool(UIContext context)
    {
        if (this.replay == null) return;

        this.hovered = this.controller.panel.preview.getViewport().isInside(context) ? this.find(context.mouseX, context.mouseY) : null;
    }

    @Override
    public boolean click(UIContext context)
    {
        if (this.replay == null || !this.controller.panel.preview.getViewport().isInside(context)) return false;

        if (context.mouseButton != 0)
        {
            boolean cancelled = context.mouseButton == 1;

            if (cancelled) this.stopTool();

            return cancelled;
        }

        People.Person person = this.find(context.mouseX, context.mouseY);

        if (person == null)
        {
            context.notifyError(CrowdKeys.lang("extract.missed"));

            return true;
        }

        Replay replay = this.extract(person.id(), person.agent().generation);

        if (replay != null) context.notifySuccess(CrowdKeys.lang("extract.done").format(replay.label.get()));

        return true;
    }

    public Replay extract(int id, int generation)
    {
        StageRenderer<?, ?> renderer = this.getRenderer();
        Replay replay = renderer == null ? null : NpcExtractor.extract(renderer, id, generation);

        this.stopTool();

        if (replay != null)
        {
            UIFilmPanel panel = this.controller.panel;

            panel.replayEditor.replaysList.replays.refreshReplayList();
            panel.replayEditor.replaysList.replays.update();
            panel.replayEditor.setReplay(replay);
            this.controller.createEntities();
            panel.replayEditor.updateChannelsList();
        }

        return replay;
    }

    @Override
    public boolean key(UIContext context)
    {
        if (this.replay == null || !context.isPressed(GLFW.GLFW_KEY_ESCAPE)) return false;

        this.stopTool();

        return true;
    }

    @Override
    public void stopTool()
    {
        this.replay = null;
        this.hovered = null;
    }

    /** A frame around whoever would be taken out. */
    @Override
    public void renderTool(WorldRenderContext context)
    {
        if (this.replay == null || this.hovered == null) return;

        CrowdAgent agent = this.hovered.agent();
        MatrixStack stack = context.matrixStack();
        BufferBuilder builder = CrowdGuides.begin();
        float r = 0.4F;
        float h = 1.95F;
        float w = 0.02F;

        stack.push();
        stack.translate(agent.x - context.camera().getPos().x, agent.y - context.camera().getPos().y, agent.z - context.camera().getPos().z);

        for (int i = 0; i < 4; i++)
        {
            float x = i % 2 == 0 ? -r : r;
            float z = i < 2 ? -r : r;

            CrowdGuides.box(builder, stack, x - w, 0F, z - w, x + w, h, z + w, 0x20e8c8, 1F);
        }

        for (float y : new float[] {0F, h})
        {
            CrowdGuides.box(builder, stack, -r - w, y - w, -r - w, r + w, y + w, -r + w, 0x20e8c8, 1F);
            CrowdGuides.box(builder, stack, -r - w, y - w, r - w, r + w, y + w, r + w, 0x20e8c8, 1F);
            CrowdGuides.box(builder, stack, -r - w, y - w, -r - w, -r + w, y + w, r + w, 0x20e8c8, 1F);
            CrowdGuides.box(builder, stack, r - w, y - w, -r - w, r + w, y + w, r + w, 0x20e8c8, 1F);
        }

        stack.pop();
        CrowdGuides.end(builder);
    }
}
