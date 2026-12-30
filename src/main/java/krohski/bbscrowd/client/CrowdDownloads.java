package krohski.bbscrowd.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Gets skins from the places that offer them to programs: the public list of MineSkin, and Mojang
 * for the skins of players. Only ever when the button for it is pressed.
 */
public class CrowdDownloads
{
    private static final String AGENT = "BBS-Crowd (https://github.com/krohski2007/BBS-Crowd)";
    private static final String TEXTURES = "https://textures.minecraft.net/texture/";

    private static volatile boolean busy;

    public static boolean isBusy()
    {
        return busy;
    }

    private static HttpClient createClient()
    {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    }

    private static HttpResponse<byte[]> get(HttpClient client, String url) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).header("User-Agent", AGENT).GET().build();

        return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
    }

    private static JsonElement getJson(HttpClient client, String url) throws Exception
    {
        HttpResponse<byte[]> response = get(client, url);

        if (response.statusCode() != 200) throw new IllegalStateException(url + " answered " + response.statusCode());

        return JsonParser.parseString(new String(response.body(), StandardCharsets.UTF_8));
    }

    /** @param done told how many skins there are more, and what went wrong if anything did; not on the game's thread */
    private static void run(BiConsumer<Integer, Exception> done, Job job)
    {
        if (busy) return;

        busy = true;

        Thread thread = new Thread(() ->
        {
            int[] count = new int[1];
            Exception error = null;

            try
            {
                job.run(createClient(), count);
            }
            catch (Exception e)
            {
                e.printStackTrace();
                error = e;
            }

            busy = false;
            CrowdSkins.refresh();
            done.accept(count[0], error);
        }, "BBS Crowd skins");

        thread.setDaemon(true);
        thread.start();
    }

    private interface Job
    {
        public void run(HttpClient client, int[] count) throws Exception;
    }

    /** Some of the latest skins people made public on MineSkin. */
    public static void downloadRandom(int wanted, BiConsumer<Integer, Exception> done)
    {
        run(done, (client, count) ->
        {
            List<String> hashes = new ArrayList<>();
            Set<String> names = new HashSet<>();
            String after = "";

            for (int page = 0; page < 6 && count[0] < wanted; page++)
            {
                JsonElement answer = getJson(client, "https://api.mineskin.org/v2/skins?size=64" + (after.isEmpty() ? "" : "&after=" + after));
                JsonArray skins = answer.isJsonArray() ? answer.getAsJsonArray() : answer.getAsJsonObject().getAsJsonArray("skins");
                String last = "";

                hashes.clear();

                for (JsonElement element : skins)
                {
                    JsonObject skin = element.getAsJsonObject();
                    JsonElement texture = skin.get("texture");
                    /* Many are pieces of one picture that a program cut up: "wall_12", "wall_13"... */
                    String name = skin.has("name") && !skin.get("name").isJsonNull() ? skin.get("name").getAsString().replaceAll("[0-9_\\\\-]+", "") : "";

                    if (skin.has("uuid")) last = skin.get("uuid").getAsString();
                    if (texture == null || !texture.isJsonPrimitive() || !name.isEmpty() && !names.add(name)) continue;

                    hashes.add(texture.getAsString());
                }

                Collections.shuffle(hashes);

                for (String hash : hashes)
                {
                    if (count[0] >= wanted) break;
                    if (hash.matches("[0-9a-f]{20,80}") && save(client, TEXTURES + hash, hash.substring(0, 16), true)) count[0] += 1;
                }

                if (last.isEmpty() || last.equals(after)) break;

                after = last;
            }
        });
    }

    /** The skins that these players wear right now. */
    public static void downloadPlayers(List<String> players, BiConsumer<Integer, Exception> done)
    {
        run(done, (client, count) ->
        {
            Exception last = null;

            for (String player : players)
            {
                if (!player.matches("[A-Za-z0-9_]{2,16}")) continue;

                try
                {
                    String id = getJson(client, "https://api.mojang.com/users/profiles/minecraft/" + player).getAsJsonObject().get("id").getAsString();
                    JsonObject profile = getJson(client, "https://sessionserver.mojang.com/session/minecraft/profile/" + id).getAsJsonObject();

                    for (JsonElement property : profile.getAsJsonArray("properties"))
                    {
                        String value = new String(Base64.getDecoder().decode(property.getAsJsonObject().get("value").getAsString()), StandardCharsets.UTF_8);
                        JsonObject textures = JsonParser.parseString(value).getAsJsonObject().getAsJsonObject("textures");

                        if (textures == null || !textures.has("SKIN")) continue;

                        String url = textures.getAsJsonObject("SKIN").get("url").getAsString().replace("http://", "https://");

                        if (url.startsWith(TEXTURES) && save(client, url, player, false)) count[0] += 1;
                    }
                }
                catch (Exception e)
                {
                    last = e;
                }
            }

            if (count[0] == 0 && last != null) throw last;
        });
    }

    /** @param picky whether to leave out what doesn't look like a person; the ones asked for by name are always fine */
    private static boolean save(HttpClient client, String url, String name, boolean picky) throws Exception
    {
        for (boolean slim : new boolean[] {false, true})
        {
            if (new File(CrowdSkins.getFolder(slim), name + ".png").exists()) return false;
        }

        HttpResponse<byte[]> response = get(client, url);

        if (response.statusCode() != 200) return false;

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(response.body()));

        if (image != null && image.getWidth() == 64 && image.getHeight() == 32) image = CrowdSkins.modernize(image);
        if (image == null || image.getWidth() != 64 || image.getHeight() != 64 || picky && !isPerson(image)) return false;

        return ImageIO.write(image, "png", new File(CrowdSkins.getFolder(CrowdSkins.isSlim(image)), name + ".png"));
    }

    /** Skins are used for all kinds of things. This one should have a head and a body, and not be all one color. */
    static boolean isPerson(BufferedImage image)
    {
        if (image.getWidth() != 64 || image.getHeight() != 64) return false;

        Set<Integer> colors = new HashSet<>();
        int[][] parts = {{8, 8, 8, 8}, {20, 20, 8, 12}, {4, 20, 4, 12}, {44, 20, 3, 12}};

        for (int[] part : parts)
        {
            for (int x = part[0]; x < part[0] + part[2]; x++)
            {
                for (int y = part[1]; y < part[1] + part[3]; y++)
                {
                    int color = image.getRGB(x, y);

                    if (color >>> 24 < 200) return false;

                    colors.add(color & 0xf8f8f8);
                }
            }
        }

        return colors.size() >= 14;
    }
}
