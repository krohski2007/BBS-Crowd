package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.colors.Colors;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** The crowds to start from. They only differ in their settings, and in the picture they have. */
public class CrowdPresets
{
    public static final List<String> ALL = List.of("street", "rush", "square", "audience", "hall", "queue", "parade", "escape");

    public static CrowdForm create(String id)
    {
        CrowdForm form = new CrowdForm();

        form.preset.set(id);
        form.name.set(CrowdKeys.lang("preset." + id).get());

        switch (id)
        {
            case "street" ->
            {
                addRoute(form, 10F);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.company.set(0.25F);
            }
            case "rush" ->
            {
                addRoute(form, 12F);
                form.count.set(40);
                form.pathWidth.set(5F);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.hurry.set(0.35F);
                form.contact.set(CrowdInput.BUMP);
                form.talkChance.set(0.15F);
            }
            case "square" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.leaveChance.set(0.3F);
                addArea(form, CrowdArea.BOUNDS, false, 16F, 0F, 0F);
            }
            case "audience" ->
            {
                CrowdAreaForm focus = addArea(form, CrowdArea.FOCUS, true, 1F, 0F, -9F);

                form.behavior.set(CrowdInput.STAND);
                form.radius.set(5F);
                focus.radius.set(24F);
            }
            case "hall" ->
            {
                form.behavior.set(CrowdInput.HALL);
                form.count.set(16);
                form.pathWidth.set(4F);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.company.set(0.5F);
                addRoute(form, 9F);
            }
            case "queue" ->
            {
                form.behavior.set(CrowdInput.QUEUE);
                form.count.set(12);
                addPoint(form, 0F, 7F);
                addPoint(form, 0F, -5F);
            }
            case "parade" ->
            {
                form.behavior.set(CrowdInput.PARADE);
                form.count.set(24);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.sizeVariation.set(0F);
                addRoute(form, 16F);
            }
            case "escape" ->
            {
                CrowdAreaForm danger = addArea(form, CrowdArea.DANGER, true, 4F, 0F, 0F);

                addRoute(form, 14F);
                form.count.set(30);
                danger.radius.set(12F);
            }
        }

        return form;
    }

    private static void addRoute(CrowdForm form, float half)
    {
        addPoint(form, 0F, -half);
        addPoint(form, 0F, 0F);
        addPoint(form, 0F, half);
    }

    private static void addPoint(CrowdForm form, float x, float z)
    {
        CrowdFormSection.addPart(form, new CrowdPointForm(), x, z);
    }

    public static CrowdAreaForm addArea(CrowdForm form, int type, boolean round, float size, float x, float z)
    {
        CrowdAreaForm area = new CrowdAreaForm();

        area.type.set(type);
        area.round.set(round);
        area.sizeX.set(size);
        area.sizeZ.set(size);

        /* What people look at is rarely on the floor */
        CrowdFormSection.addPart(form, area, x, z).transform.get().translate.y = type == CrowdArea.FOCUS ? 1.6F : 0F;

        return area;
    }

    private static String getPicture(CrowdForm form)
    {
        if (ALL.contains(form.preset.get())) return form.preset.get();

        return switch (form.behavior.get())
        {
            case CrowdInput.WANDER -> "square";
            case CrowdInput.STAND -> "audience";
            case CrowdInput.QUEUE -> "queue";
            case CrowdInput.PARADE -> "parade";
            case CrowdInput.HALL -> "hall";
            default -> form.hurry.get() > 0F ? "rush" : "street";
        };
    }

    /** What a crowd looks like in lists: a picture of what it does, with its name when there is room. */
    public static void renderPicture(CrowdForm form, UIContext context, int x1, int y1, int x2, int y2)
    {
        int width = x2 - x1;
        int height = y2 - y1;
        String name = form.name.get();
        boolean titled = !name.isEmpty() && height > width && width >= 46;
        /* Rows of lists only show the middle half of their pictures */
        int size = width == height && width <= 40 ? width / 2 : Math.min(width, height) - (width > 30 ? 6 : 0);
        int x = x1 + (width - size) / 2;
        int y = y1 + (height - size - (titled ? 14 : 0)) / 2;
        Texture texture = BBSModClient.getTextures().getTexture(new Link(BBSCrowd.MOD_ID, "textures/" + getPicture(form) + ".png"), GL11.GL_LINEAR);

        context.batcher.fullTexturedBox(texture, Colors.WHITE, x, y, size, size);

        if (titled)
        {
            String label = context.batcher.getFont().limitToWidth(name, width - 2);

            context.batcher.textShadow(label, x1 + (width - context.batcher.getFont().getWidth(label)) / 2F, y + size + 5);
        }
    }
}
