package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.FightSideForm;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.colors.Colors;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** The crowds, roads and fights to start from. They only differ in their settings, and in the picture they have. */
public class CrowdPresets
{
    public static final List<String> ALL = List.of("street", "rush", "square", "audience", "hall", "queue", "parade", "escape", "village");
    public static final List<String> TRAFFIC = List.of("road", "jam", "bikes", "highway");
    public static final List<String> FIGHTS = List.of("battle", "brawl", "duel", "shootout");

    public static Form createAny(String id)
    {
        return TRAFFIC.contains(id) ? createTraffic(id) : FIGHTS.contains(id) ? createFight(id) : create(id);
    }

    public static TrafficForm createTraffic(String id)
    {
        TrafficForm form = new TrafficForm();
        float half = 24F;

        form.preset.set(id);
        form.name.set(CrowdKeys.lang("preset." + id).get());

        switch (id)
        {
            case "jam" ->
            {
                form.count.set(28);
                form.speed.set(3F);
                form.gap.set(0.9F);
            }
            case "bikes" ->
            {
                form.count.set(26);
                form.speed.set(6F);
                form.cars.set(2);
                form.taxis.set(0);
                form.vans.set(0);
                form.trucks.set(0);
                form.bikes.set(20);
            }
            case "highway" ->
            {
                half = 40F;
                form.count.set(24);
                form.lanes.set(2);
                form.laneWidth.set(3.5F);
                form.speed.set(18F);
                form.bikes.set(0);
                form.trucks.set(2);
            }
            default -> {}
        }

        for (float z : new float[] {-half, 0F, half}) CrowdRoutes.addPoint(form, 0, 0F, z);

        return form;
    }

    public static FightForm createFight(String id)
    {
        FightForm form = new FightForm();
        float half = 11F;

        form.preset.set(id);
        form.name.set(CrowdKeys.lang("preset." + id).get());

        switch (id)
        {
            case "brawl" ->
            {
                half = 3.5F;
                form.style.set(FightInput.BRAWL);
                form.width.set(4F);
                setCount(form, 3);
                form.outcome.set(FightInput.ENDLESS);
                form.bodyTime.set(0F);
            }
            case "duel" ->
            {
                half = 4F;
                form.width.set(2F);
                setCount(form, 1);
                form.sides[0].weapon.set(Weapon.SWORD.ordinal() + 1);
                form.sides[1].weapon.set(Weapon.SWORD.ordinal() + 1);
                form.pace.set(0.25F);
                form.bodyTime.set(0F);
            }
            case "shootout" ->
            {
                half = 11F;
                form.style.set(FightInput.SHOOTOUT);
                form.width.set(12F);
                setCount(form, 6);
                form.outcome.set(FightInput.ENDLESS);
            }
            default ->
            {
                half = 14F;
                form.width.set(16F);
                setCount(form, 20);
            }
        }

        for (int i = 0; i < 2; i++)
        {
            FightSideForm side = new FightSideForm();

            side.side.set(i);
            CrowdFormSection.addPart(form, side, 0F, i == 0 ? -half : half);
        }

        return form;
    }

    private static void setCount(FightForm form, int count)
    {
        for (FightForm.Side side : form.sides) side.count.set(count);
    }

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
            case "village" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.count.set(16);
                form.walkSpeed.set(1.4F);
                form.talkChance.set(0.7F);
                form.sizeVariation.set(0F);
                addVillagers(form);
                addArea(form, CrowdArea.BOUNDS, false, 18F, 0F, 0F);
            }
        }

        return form;
    }

    /** Villagers of all trades, and a child or two. */
    private static void addVillagers(CrowdForm form)
    {
        for (String job : new String[] {"none", "farmer", "librarian", "fletcher", "shepherd", "butcher", "cleric", "toolsmith", "mason"})
        {
            addVillager(form, "{VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:" + job + "\",level:2}}", 2);
        }

        addVillager(form, "{Age:-24000,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:none\",level:1}}", 3);
    }

    private static void addVillager(CrowdForm form, String data, int weight)
    {
        CrowdVariant variant = form.variants.addVariant();
        MobForm villager = new MobForm();

        villager.mobID.set("minecraft:villager");
        villager.mobNBT.set(data);
        variant.setForm(villager);
        variant.weight.set(weight);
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

    static String getPicture(TrafficForm form)
    {
        return TRAFFIC.contains(form.preset.get()) ? form.preset.get() : form.lanes.get() > 1 ? "highway" : "road";
    }

    static String getPicture(FightForm form)
    {
        String preset = form.preset.get();

        /* The duel is a battle, too, but the others are something else entirely */
        return switch (form.style.get())
        {
            case FightInput.BRAWL -> "brawl";
            case FightInput.SHOOTOUT -> "shootout";
            default -> preset.equals("duel") ? "duel" : "battle";
        };
    }

    static String getPicture(CrowdForm form)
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

    /** What it looks like in lists: a picture of what it does, with its name when there is room. */
    public static void renderPicture(Form form, String picture, UIContext context, int x1, int y1, int x2, int y2)
    {
        int width = x2 - x1;
        int height = y2 - y1;
        String name = form.name.get();
        boolean titled = !name.isEmpty() && height > width && width >= 46;
        /* Rows of lists only show the middle half of their pictures */
        int size = width == height && width <= 40 ? width / 2 : Math.min(width, height) - (width > 30 ? 6 : 0);
        int x = x1 + (width - size) / 2;
        int y = y1 + (height - size - (titled ? 14 : 0)) / 2;
        Texture texture = BBSModClient.getTextures().getTexture(new Link(BBSCrowd.MOD_ID, "textures/" + picture + ".png"), GL11.GL_LINEAR);

        context.batcher.fullTexturedBox(texture, Colors.WHITE, x, y, size, size);

        if (titled)
        {
            String label = context.batcher.getFont().limitToWidth(name, width - 2);

            context.batcher.textShadow(label, x1 + (width - context.batcher.getFont().getWidth(label)) / 2F, y + size + 5);
        }
    }
}
