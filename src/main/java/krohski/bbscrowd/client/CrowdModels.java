package krohski.bbscrowd.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.sim.CrowdMode;
import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.resources.Link;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The models people without a model of their own wear: BBS's Steve and Alex with elbows and knees, and animations for
 * everything NPCs do. They are put into the models folder, where they can be picked like any other.
 */
public class CrowdModels
{
    public static final String WIDE = "crowd/wide";
    public static final String SLIM = "crowd/slim";

    /** The same without everything a crowd has no use for, like bones for armor and for posing by hand */
    private static final String LIGHT_WIDE = "crowd/light/wide";
    private static final String LIGHT_SLIM = "crowd/light/slim";

    /** Goes up when the animations change, so that older copies get replaced */
    private static final int VERSION = 7;

    /** Everything else, by the folder it goes into, with the texture it has when nothing else is set */
    private static final Map<String, List<String>> PROPS = Map.of(
        "vehicles", List.of("car:car_red", "taxi", "van:van_white", "truck:truck_white", "bus:bus_teal", "bike:bike_red", "police"),
        "weapons", List.of("sword", "axe", "hammer", "spear", "shield:shield_red", "bow", "arrow", "pistol", "rifle", "staff:staff_blue", "club"),
        "props", List.of("crate", "crates", "barrel", "sandbags", "stripe", "traffic_light", "bus_stop", "stall:stall_red", "table", "barrel_table", "bar", "campfire", "stool", "banner:banner_red", "wreck", "embers"),
        "items", List.of("umbrella:umbrella_red", "phone:phone_black", "coffee", "handbag:handbag_brown", "shopping:shopping_white", "briefcase:briefcase_brown", "torch", "basket", "tankard", "parcel", "bottle:bottle_green", "lute", "tray", "rag"),
        "hats", List.of("wizard_hat:wizard_hat_blue", "straw_hat", "cap:cap_green", "crown", "horns", "goblin_ears:goblin_ears_1"),
        "horses", List.of("horse:horse_brown", "cart", "carriage:carriage_red"),
        "monsters", List.of("ogre", "golem")
    );

    private static boolean ready;

    public static boolean isOwn(String model)
    {
        return !toLight(model).equals(model) || !toFull(model).equals(model);
    }

    /** Whether its bones are called like those of the addon's people: its monsters, too. */
    public static boolean hasOwnBones(String model)
    {
        return isOwn(model) || model.startsWith("crowd/monsters/");
    }

    /** What is worn in a crowd instead of the given model. */
    public static String toLight(String model)
    {
        return WIDE.equals(model) ? LIGHT_WIDE : SLIM.equals(model) ? LIGHT_SLIM : model;
    }

    /** What to give to somebody who leaves the crowd. */
    public static String toFull(String model)
    {
        return LIGHT_WIDE.equals(model) ? WIDE : LIGHT_SLIM.equals(model) ? SLIM : model;
    }

    /** How fast the legs go in the animations, in blocks per second. */
    public static float getSpeed(CrowdMode mode)
    {
        return switch (mode)
        {
            case RUN, CHARGE -> 5F;
            case PANIC -> 5.5F;
            default -> 1.75F;
        };
    }

    public static void setup()
    {
        if (ready) return;

        ready = create("steve_bends", WIDE, "wide", false)
            & create("alex_bends", SLIM, "slim", false)
            & create("steve_bends", LIGHT_WIDE, "wide", true)
            & create("alex_bends", LIGHT_SLIM, "slim", true)
            & createProps();
    }

    private static boolean createProps()
    {
        boolean done = true;

        for (Map.Entry<String, List<String>> entry : PROPS.entrySet())
        {
            for (String prop : entry.getValue())
            {
                String name = prop.split(":")[0];

                done &= createProp(entry.getKey() + "/" + name, name, prop.substring(prop.indexOf(':') + 1));
            }
        }

        return done;
    }

    /** They are models like any other, so they can be used without a crowd as well. */
    private static boolean createProp(String id, String name, String texture)
    {
        File folder = BBSMod.getAssetsPath("models/crowd/" + id);
        File marker = new File(folder, "version.txt");

        try
        {
            if (isCurrent(marker)) return true;

            JsonObject config = new JsonObject();

            config.addProperty("texture", BBSCrowd.MOD_ID + ":textures/props/" + texture + ".png");
            config.addProperty("procedural", false);
            config.addProperty("culling", true);

            JsonObject model = read(new Link(BBSCrowd.MOD_ID, "models/" + name + "/model.bbs.json"));

            if (id.startsWith("monsters/"))
            {
                /* Only what monsters do */
                JsonObject all = read(new Link(BBSCrowd.MOD_ID, "animations/person.json"));
                JsonObject animations = new JsonObject();

                for (String key : all.keySet())
                {
                    if (key.startsWith("giant_") || key.startsWith("cheer") || key.equals("roar") || key.equals("walk") || key.equals("idle")) animations.add(key, all.get(key));
                }

                model.add("animations", animations);
            }

            folder.mkdirs();
            Files.writeString(new File(folder, name + ".bbs.json").toPath(), new Gson().toJson(model));
            Files.writeString(new File(folder, "config.json").toPath(), new Gson().toJson(config));
            Files.writeString(marker.toPath(), String.valueOf(VERSION));

            return true;
        }
        catch (Exception e)
        {
            System.err.println("[BBS Crowd] Couldn't create the model crowd/" + id);
            e.printStackTrace();

            return false;
        }
    }

    private static boolean isCurrent(File marker) throws IOException
    {
        return marker.isFile() && Files.readString(marker.toPath()).trim().equals(String.valueOf(VERSION));
    }

    private static boolean create(String source, String id, String name, boolean light)
    {
        File folder = BBSMod.getAssetsPath("models/" + id);
        File marker = new File(folder, "version.txt");

        try
        {
            if (isCurrent(marker))
            {
                return true;
            }

            JsonObject model = read(Link.assets("models/player/" + source + "/model.bbs.json"));
            JsonObject config = read(Link.assets("models/player/" + source + "/config.json"));
            JsonObject animations = read(new Link(BBSCrowd.MOD_ID, "animations/person.json"));

            model.add("animations", animations);
            config.addProperty("procedural", false);
            config.add("welds", createWelds());

            if (light)
            {
                strip(model.getAsJsonObject("model").getAsJsonObject("groups"));

                for (String key : new String[] {"items_main", "items_off", "armor_slots", "fp_main", "fp_offhand"}) config.remove(key);
            }

            folder.mkdirs();
            Files.writeString(new File(folder, name + ".bbs.json").toPath(), new Gson().toJson(model));
            Files.writeString(new File(folder, "config.json").toPath(), new Gson().toJson(config));
            Files.writeString(marker.toPath(), String.valueOf(VERSION));

            return true;
        }
        catch (Exception e)
        {
            System.err.println("[BBS Crowd] Couldn't create the model " + id);
            e.printStackTrace();

            return false;
        }
    }

    /** Take out all bones that neither have anything on them nor lead to something, apart from the hands. */
    private static void strip(JsonObject groups)
    {
        Set<String> needed = new HashSet<>(List.of("right_arm_item", "left_arm_item"));

        for (String name : groups.keySet())
        {
            JsonArray cubes = groups.getAsJsonObject(name).getAsJsonArray("cubes");

            if (cubes != null && !cubes.isEmpty()) needed.add(name);
        }

        for (String name : new ArrayList<>(needed))
        {
            JsonObject group = groups.getAsJsonObject(name);

            while (group != null && group.has("parent"))
            {
                String parent = group.get("parent").getAsString();

                needed.add(parent);
                group = groups.getAsJsonObject(parent);
            }
        }

        for (String name : new ArrayList<>(groups.keySet()))
        {
            if (!needed.contains(name)) groups.remove(name);
        }
    }

    /** Without these there would be a gap at the back of every elbow and knee that bends. */
    private static JsonArray createWelds()
    {
        JsonArray welds = new JsonArray();

        for (String side : new String[] {"left", "right"})
        {
            for (String[] joint : new String[][] {{"elbow", "arm"}, {"knee", "leg"}})
            {
                JsonObject weld = new JsonObject();

                weld.addProperty("source_bone", side + "_" + joint[0]);
                weld.addProperty("source_face", "top");
                weld.addProperty("target_bone", side + "_" + joint[1]);
                weld.addProperty("target_face", "bottom");
                welds.add(weld);
            }
        }

        return welds;
    }

    private static JsonObject read(Link link) throws Exception
    {
        try (InputStream stream = BBSMod.getProvider().getAsset(link); Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8))
        {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
