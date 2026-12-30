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
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The models people without a model of their own wear: BBS's Steve and Alex with elbows and knees, and animations for
 * everything NPCs do. They are put into the models folder, where they can be picked like any other.
 */
public class CrowdModels
{
    public static final String WIDE = "crowd/wide";
    public static final String SLIM = "crowd/slim";

    /** Goes up when the animations change, so that older copies get replaced */
    private static final int VERSION = 2;

    private static boolean ready;

    public static boolean isOwn(String model)
    {
        return WIDE.equals(model) || SLIM.equals(model);
    }

    /** How fast the legs go in the animations, in blocks per second. */
    public static float getSpeed(CrowdMode mode)
    {
        return switch (mode)
        {
            case RUN -> 5F;
            case PANIC -> 5.5F;
            default -> 1.75F;
        };
    }

    public static void setup()
    {
        if (ready) return;

        ready = create("steve_bends", WIDE, "wide") && create("alex_bends", SLIM, "slim");
    }

    private static boolean create(String source, String id, String name)
    {
        File folder = BBSMod.getAssetsPath("models/" + id);
        File marker = new File(folder, "version.txt");

        try
        {
            if (marker.isFile() && Files.readString(marker.toPath()).trim().equals(String.valueOf(VERSION)))
            {
                return true;
            }

            JsonObject model = read(Link.assets("models/player/" + source + "/model.bbs.json"));
            JsonObject config = read(Link.assets("models/player/" + source + "/config.json"));
            JsonObject animations = read(new Link(BBSCrowd.MOD_ID, "animations/person.json"));

            model.add("animations", animations);
            config.addProperty("procedural", false);
            config.add("welds", createWelds());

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
