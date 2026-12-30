package krohski.bbscrowd.smoke;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.client.CrowdSkins;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdVariant;
import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.camera.clips.overwrite.IdleClip;
import mchorse.bbs_mod.camera.data.Position;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.Films;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.forms.ModelForm;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

/** {@code gradlew runSmoke -Pbench}: how long a frame takes with crowds of different sizes and models. */
public class Bench extends Script
{
    private long started;
    private int frames;
    private double empty;

    private static void copy(String name, String... without) throws Exception
    {
        File from = BBSMod.getAssetsPath("models/crowd/wide");
        File to = BBSMod.getAssetsPath("models/crowdtest/" + name);

        to.mkdirs();
        Files.writeString(new File(to, name + ".bbs.json").toPath(), Files.readString(new File(from, "wide.bbs.json").toPath()));

        JsonObject config = JsonParser.parseString(Files.readString(new File(from, "config.json").toPath())).getAsJsonObject();

        for (String key : without) config.remove(key);

        Files.writeString(new File(to, "config.json").toPath(), config.toString());
    }

    private void play(String model, int count, float distance)
    {
        Film film = new Film();
        IdleClip clip = new IdleClip();

        film.setId("bench");
        clip.duration.set(100000);
        clip.position.set(new Position(0F, -56F, -distance, 180F, 12F));
        film.camera.addClip(clip);

        if (count > 0 && !model.isEmpty() && !model.contains("/"))
        {
            mchorse.bbs_mod.forms.forms.Form form = CrowdPresets.createAny(model.equals("cars") ? "road" : model.equals("fight") ? "battle" : "shootout");
            Replay replay = film.replays.addReplay();

            if (form instanceof krohski.bbscrowd.forms.TrafficForm traffic)
            {
                traffic.count.set(count);
                traffic.lanes.set(3);
            }
            else if (form instanceof krohski.bbscrowd.forms.FightForm fight)
            {
                for (var side : fight.sides) side.count.set(count / 2);

                fight.width.set(30F);
            }

            replay.form.set(form);
            replay.keyframes.x.insert(0F, 0D);
            replay.keyframes.y.insert(0F, -60D);
            replay.keyframes.z.insert(0F, 14D);
            replay.keyframes.bodyYaw.insert(0F, 90D);
        }
        else if (count > 0)
        {
            CrowdForm form = CrowdPresets.create("square");
            Replay replay = film.replays.addReplay();

            form.count.set(count);
            form.renderDistance.set(300F);
            form.fadeStyle.set(CrowdForm.FADE_NONE);
            form.leaveChance.set(0F);

            for (var part : form.parts.getAllTyped())
            {
                if (part.getForm() instanceof krohski.bbscrowd.forms.CrowdAreaForm area)
                {
                    area.sizeX.set(34F);
                    area.sizeZ.set(24F);
                }
            }

            if (!model.isEmpty())
            {
                CrowdVariant variant = form.variants.addVariant();
                ModelForm look = new ModelForm();

                look.model.set(model);
                variant.setForm(look);
                variant.skins.set(CrowdVariant.SKINS_WIDE);
            }

            replay.form.set(form);
            replay.keyframes.x.insert(0F, 0D);
            replay.keyframes.y.insert(0F, -60D);
            replay.keyframes.z.insert(0F, 14D);
        }

        Films.playFilm(film, false);
    }

    private void measure(String model, int count, float distance)
    {
        this.then(5, () -> this.play(model, count, distance));
        this.then(60, () ->
        {
            this.frames = 0;
            this.started = System.nanoTime();
        });
        this.when(() -> System.nanoTime() - this.started > 4000000000L, () ->
        {
            double time = (System.nanoTime() - this.started) / 1000000D / Math.max(1, this.frames);

            if (count == 0) this.empty = time;

            System.out.println(String.format("[smoke] bench %-22s %3d people, %3.0f away: %6.2f ms, %6.2f for the crowd", model.isEmpty() ? "as it is" : model, count, distance, time, time - this.empty));
            if (count == 300) shot("bench_" + model.replace('/', '_') + "_" + (int) distance);
            Films.stopFilm("bench");
        });
    }

    @Override
    protected void plan()
    {
        WorldRenderEvents.END.register((context) -> this.frames += 1);

        this.then(60, () ->
        {
            MinecraftClient client = MinecraftClient.getInstance();

            client.options.hudHidden = true;
            client.options.getMaxFps().setValue(260);
            client.getWindow().setFramerateLimit(260);
            client.options.getEnableVsync().setValue(false);
            command("gamerule doDaylightCycle false");
            command("time set noon");
            command("gamemode spectator @a");
            command("tp @a 0 -53 -13 0 35");
            skipTours();
            CrowdSkins.getSkins();

            try
            {
                copy("same");
                copy("no_welds", "welds");
                copy("no_items", "items_main", "items_off", "armor_slots");
                copy("neither", "welds", "items_main", "items_off", "armor_slots");
            }
            catch (Exception e)
            {
                e.printStackTrace(System.out);
            }
        });

        this.measure("", 0, 8F);

        for (int count : List.of(50, 100, 300)) this.measure("", count, 8F);

        this.measure("player/steve", 300, 8F);
        this.measure("fight", 100, 8F);
        this.measure("shootout", 100, 8F);
        this.measure("cars", 60, 8F);
        this.measure("", 0, 60F);
        this.measure("", 300, 60F);
        this.measure("fight", 300, 60F);
    }
}
