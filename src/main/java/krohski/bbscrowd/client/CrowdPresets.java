package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.FightSideForm;
import krohski.bbscrowd.forms.StageForm;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.forms.TrafficSpotForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.Place;
import krohski.bbscrowd.sim.TrafficInput;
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
    public static final List<String> ALL = List.of("street", "rush", "square", "audience", "hall", "queue", "parade", "escape", "village", "evening", "fans");
    public static final List<String> TALES = List.of("market", "tavern", "farm", "country", "cavalry", "monsters", "boss", "magic", "tavern_brawl", "aftermath");
    private static final List<String> TALE_ROADS = List.of("country");
    private static final List<String> TALE_FIGHTS = List.of("cavalry", "monsters", "boss", "magic", "tavern_brawl", "aftermath");
    public static final List<String> TRAFFIC = List.of("road", "jam", "bikes", "highway", "crossroads", "bus_stop", "accident");
    public static final List<String> FIGHTS = List.of("battle", "brawl", "duel", "shootout");

    public static final List<String> CHASES = List.of("chase", "pursuit");

    public static Form createAny(String id)
    {
        return TRAFFIC.contains(id) || TALE_ROADS.contains(id) ? createTraffic(id) : FIGHTS.contains(id) || TALE_FIGHTS.contains(id) ? createFight(id) : CHASES.contains(id) ? createChase(id) : create(id);
    }

    /** In front of a stall, and around it, is where people are. */
    public static CrowdPlaceForm addPlace(CrowdForm form, int type, float x, float z, float turn)
    {
        CrowdPlaceForm place = new CrowdPlaceForm();

        place.type.set(type);
        CrowdFormSection.addPart(form, place, x, z).transform.get().rotate.y = (float) Math.toRadians(turn);

        return place;
    }

    public static TrafficForm createTraffic(String id)
    {
        TrafficForm form = new TrafficForm();
        float half = 24F;

        form.preset.set(id);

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
            case "crossroads" ->
            {
                half = 30F;
                form.count.set(16);
                form.lights.set(true);
                CrowdRoutes.addPoint(form, 1, -half, 0F);
                CrowdRoutes.addPoint(form, 1, half, 0F);
            }
            case "bus_stop" ->
            {
                half = 32F;
                form.count.set(8);
                form.buses.set(4);
                form.taxis.set(2);
                addSpot(form, TrafficInput.STOP, 4F, 0F);
            }
            case "country" ->
            {
                half = 30F;
                form.count.set(8);
                form.speed.set(3.2F);
                form.laneWidth.set(2.4F);
                form.cars.set(0);
                form.taxis.set(0);
                form.vans.set(0);
                form.trucks.set(0);
                form.buses.set(0);
                form.bikes.set(0);
                form.horses.set(4);
                form.carts.set(4);
                form.carriages.set(2);
            }
            case "accident" ->
            {
                half = 32F;
                form.count.set(12);
                form.bikes.set(0);
                addSpot(form, TrafficInput.CRASH, 1.5F, 4F);
            }
            default -> {}
        }

        form.autoSky.set(true);

        for (float z : new float[] {-half, 0F, half}) CrowdRoutes.addPoint(form, 0, 0F, z);

        return form;
    }

    /** On the side of those who drive along Z. */
    public static TrafficSpotForm addSpot(TrafficForm form, int type, float x, float z)
    {
        TrafficSpotForm spot = new TrafficSpotForm();

        spot.type.set(type);
        CrowdFormSection.addPart(form, spot, -x, z);

        return spot;
    }

    public static ChaseForm createChase(String id)
    {
        ChaseForm form = new ChaseForm();
        float half = 22F;

        form.preset.set(id);

        form.scatter.set(0.7F);

        if (id.equals("pursuit"))
        {
            half = 45F;
            form.drives.set(true);
            form.cops.set(0);
            form.cars.set(3);
            form.speed.set(13F);
            form.gap.set(6F);
        }

        for (float z : new float[] {-half, 0F, half}) CrowdRoutes.addPoint(form, 0, 0F, z);

        return form;
    }

    public static FightForm createFight(String id)
    {
        FightForm form = new FightForm();
        float half = 11F;

        form.preset.set(id);

        form.version.set(1);

        switch (id)
        {
            case "brawl" ->
            {
                half = 3F;
                form.style.set(FightInput.BRAWL);
                form.width.set(5F);
                form.spread.set(true);
                setCount(form, 4);
                form.outcome.set(FightInput.ENDLESS);
                form.bodyTime.set(0F);
            }
            case "tavern_brawl" ->
            {
                half = 2.6F;
                form.style.set(FightInput.BRAWL);
                form.width.set(5F);
                form.spread.set(true);
                form.things.set(true);
                form.mingle.set(true);
                setCount(form, 4);
                form.outcome.set(FightInput.ENDLESS);
                form.bodyTime.set(0F);

                for (FightForm.Side side : form.sides) side.outfit.set(FightForm.OUTFIT_FOLK);
            }
            case "cavalry" ->
            {
                half = 22F;
                form.width.set(18F);
                form.sides[0].count.set(14);
                form.sides[0].riders.set(1F);
                form.sides[1].count.set(24);
            }
            case "monsters" ->
            {
                half = 14F;
                form.width.set(15F);
                form.sides[0].count.set(18);
                form.sides[1].count.set(26);
                form.sides[1].outfit.set(FightForm.OUTFIT_GOBLIN);
                form.sides[1].color.set(2);
            }
            case "boss" ->
            {
                half = 11F;
                form.width.set(14F);
                form.sides[0].count.set(22);
                form.sides[1].count.set(1);
                form.sides[1].bosses.set(1);
                form.sides[1].outfit.set(FightForm.OUTFIT_ORC);
                form.bodyTime.set(12F);
            }
            case "magic" ->
            {
                half = 10F;
                form.width.set(13F);
                setCount(form, 14);

                for (FightForm.Side side : form.sides) side.mages.set(0.35F);
            }
            case "aftermath" ->
            {
                half = 12F;
                form.width.set(20F);
                setCount(form, 0);
                form.ruins.set(1F);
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
        form.autoSky.set(true);
        form.version.set(1);

        switch (id)
        {
            case "street" ->
            {
                addRoute(form, 10F);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.company.set(0.25F);
                form.items.set(0.4F);
            }
            case "evening" ->
            {
                addRoute(form, 14F);
                form.count.set(24);
                form.pathWidth.set(4F);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.company.set(0.4F);
                form.items.set(0.35F);
                form.night.set(true);
                form.nightShare.set(0.6F);
                form.windows.set(true);
            }
            case "fans" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.count.set(24);
                form.star.set(StageForm.EVERYONE);
                form.starRange.set(16F);
                form.surround.set(true);
                form.items.set(0.6F);
                form.reactChance.set(0.6F);
                addArea(form, CrowdArea.BOUNDS, false, 22F, 0F, 0F);
            }
            case "rush" ->
            {
                addRoute(form, 12F);
                form.count.set(40);
                form.pathWidth.set(5F);
                form.pathEnds.set(CrowdInput.END_FADE);
                form.hurry.set(0.35F);
                form.items.set(0.4F);
                form.contact.set(CrowdInput.BUMP);
                form.talkChance.set(0.15F);
            }
            case "square" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.leaveChance.set(0.3F);
                form.items.set(0.35F);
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
                form.leaveChance.set(0.15F);
                form.items.set(0.3F);
                form.autoDoors.set(true);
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
            case "market" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.count.set(22);
                form.walkSpeed.set(1.6F);
                form.outfit.set(1);
                form.items.set(0.2F);
                form.itemStyle.set(1);
                form.umbrellas.set(0F);
                form.leaveChance.set(0.15F);
                form.mingle.set(CrowdInput.MINGLE_DODGE);

                /* Two rows with a street in between */
                for (int i = 0; i < 3; i++)
                {
                    addPlace(form, Place.STALL, -4.4F, -4.4F + i * 4.4F, -90F).goods.set(new int[] {1, 2, 3}[i]);
                    addPlace(form, Place.STALL, 4.4F, -4.4F + i * 4.4F, 90F).goods.set(new int[] {4, 6, 7}[i]);
                }

                CrowdAreaForm bounds = addArea(form, CrowdArea.BOUNDS, false, 20F, 0F, 0F);

                bounds.sizeX.set(7.2F);
            }
            case "farm" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.count.set(22);
                form.walkSpeed.set(0.9F);
                form.runSpeed.set(4F);
                form.stopChance.set(0.85F);
                form.spacing.set(1.5F);
                form.talking.set(false);
                form.reactChance.set(0F);
                form.sizeVariation.set(0.1F);
                form.umbrellas.set(0F);
                form.nightShare.set(1F);

                for (String animal : new String[] {"chicken:6", "sheep:5", "cow:3", "pig:3", "goat:1", "cat:1", "wolf:1"})
                {
                    addMob(form, "minecraft:" + animal.split(":")[0], "", Integer.parseInt(animal.split(":")[1]));
                }

                addArea(form, CrowdArea.BOUNDS, false, 16F, 0F, 0F);
            }
            case "tavern" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.count.set(4);
                form.walkSpeed.set(1.5F);
                form.outfit.set(1);
                form.umbrellas.set(0F);
                form.mingle.set(CrowdInput.MINGLE_DODGE);
                addPlace(form, Place.BAR, 0F, 5.2F, 0F).waiters.set(2);
                addPlace(form, Place.TABLE, -2.6F, 0.6F, 0F);
                addPlace(form, Place.TABLE, 2.6F, 0.6F, 0F);
                addPlace(form, Place.TABLE, -2.6F, -3.6F, 0F);
                addPlace(form, Place.BARREL, 2.4F, -3.4F, 0F);
                addPlace(form, Place.MUSICIAN, -4.2F, 4.4F, 20F);
                addArea(form, CrowdArea.BOUNDS, false, 11F, 0F, 0F);
            }
            case "village" ->
            {
                form.behavior.set(CrowdInput.WANDER);
                form.count.set(16);
                form.walkSpeed.set(1.4F);
                form.talkChance.set(0.7F);
                form.sizeVariation.set(0F);
                form.umbrellas.set(0F);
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
        addMob(form, "minecraft:villager", data, weight);
    }

    private static void addMob(CrowdForm form, String id, String data, int weight)
    {
        CrowdVariant variant = form.variants.addVariant();
        MobForm villager = new MobForm();

        villager.mobID.set(id);
        if (!data.isEmpty()) villager.mobNBT.set(data);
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

    public static CrowdAreaForm addArea(Form form, int type, boolean round, float size, float x, float z)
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
        return TRAFFIC.contains(form.preset.get()) || TALES.contains(form.preset.get()) ? form.preset.get() : form.lanes.get() > 1 ? "highway" : "road";
    }

    static String getPicture(FightForm form)
    {
        String preset = form.preset.get();

        if (TALES.contains(preset)) return preset;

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
        if (ALL.contains(form.preset.get()) || TALES.contains(form.preset.get())) return form.preset.get();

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
