package krohski.bbscrowd.smoke;

import krohski.bbscrowd.client.CrowdFilms;
import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.client.ExtractTool;
import krohski.bbscrowd.client.NpcExtractor;
import krohski.bbscrowd.client.People;
import krohski.bbscrowd.client.StageRenderer;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.camera.clips.overwrite.IdleClip;
import mchorse.bbs_mod.camera.data.Position;
import mchorse.bbs_mod.data.types.MapType;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.Films;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIScreen;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Plays through the addon in a real game and takes pictures of it. */
public class SmokeTest extends Script
{
    private Film film;
    private Replay replay;
    private UIFormPalette palette;

    private static CrowdVariant addVariant(CrowdForm form, Form look)
    {
        CrowdVariant variant = form.variants.addVariant();

        variant.setForm(look);

        return variant;
    }

    private static ModelForm model(String id)
    {
        ModelForm form = new ModelForm();

        form.model.set(id);

        return form;
    }

    private static CrowdForm createCrowd()
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm avoid = new CrowdAreaForm();
        CrowdAreaForm danger = new CrowdAreaForm();
        MobForm villager = new MobForm();

        villager.mobID.set("minecraft:villager");
        form.count.set(40);
        form.talkChance.set(1F);
        form.pathWidth.set(5F);
        addVariant(form, model("player/steve"));
        addVariant(form, model("player/alex_bends"));
        addVariant(form, model("emoticons/steve"));
        addVariant(form, villager);

        CrowdFormSection.addPart(form, new CrowdPointForm(), -12F, 0F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), -4F, 4F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), 4F, -2F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), 12F, 3F);

        avoid.type.set(CrowdArea.AVOID);
        avoid.sizeX.set(2F);
        avoid.sizeZ.set(2F);
        CrowdFormSection.addPart(form, avoid, 0F, 1F);

        danger.type.set(CrowdArea.DANGER);
        danger.enabled.set(false);
        danger.radius.set(4F);
        CrowdFormSection.addPart(form, danger, 8F, 0F);

        return form;
    }

    private Form scare()
    {
        CrowdForm form = (CrowdForm) FormUtils.copy(this.replay.form.get());

        form.panic.set(true);

        return form;
    }

    /** The model with animations of its own, made by the build workflow */
    private Form createCitizens(boolean panic, boolean gather)
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm area = new CrowdAreaForm();

        form.count.set(16);
        form.talkChance.set(1F);
        form.panic.set(panic);
        form.gather.set(gather);
        area.sizeX.set(14F);
        area.sizeZ.set(8F);
        addVariant(form, model("crowdtest/citizen"));
        CrowdFormSection.addPart(form, area, 0F, 0F);

        return form;
    }

    private static UIFilmPanel panel()
    {
        return BBSModClient.getDashboard().getPanel(UIFilmPanel.class);
    }

    private void show(Form form)
    {
        this.replay.form.set(form);
        panel().getController().createEntities();
    }

    private static void mouse(String... command)
    {
        List<String> arguments = new ArrayList<>(List.of("xdotool"));

        arguments.addAll(List.of(command));

        try
        {
            new ProcessBuilder(arguments).inheritIO().start().waitFor();
        }
        catch (Exception e)
        {
            e.printStackTrace(System.out);
        }
    }

    @Override
    protected void plan()
    {
        MinecraftClient client = MinecraftClient.getInstance();

        this.then(60, () ->
        {
            client.options.hudHidden = true;
            command("gamerule doDaylightCycle false");
            command("gamerule sendCommandFeedback false");
            command("time set noon");
            command("fill 3 -61 -10 14 -61 10 minecraft:stone_bricks");
            command("fill 3 -60 -10 14 -60 10 minecraft:stone_bricks");
            command("fill -8 -60 6 -2 -57 6 minecraft:bricks");
            command("gamemode spectator @a");
            command("tp @a 0 -53 -13 0 35");
            skipTours();
        });
        this.then(60, () ->
        {
            /* What goes into a film has to come out the same */
            CrowdForm form = createCrowd();
            Form copy = FormUtils.copy(form);

            if (!form.toData().toString().equals(copy.toData().toString())) throw new IllegalStateException("The crowd is different after loading");
            if (((CrowdForm) copy).variants.getAllTyped().get(2).getForm() == null) throw new IllegalStateException("Models got lost");

            this.film = new Film();
            this.film.setId("crowd_smoke");
            this.replay = this.film.replays.addReplay();
            this.replay.form.set(form);
            this.replay.keyframes.x.insert(0F, 0D);
            this.replay.keyframes.y.insert(0F, -60D);
            this.replay.keyframes.z.insert(0F, 0D);

            IdleClip clip = new IdleClip();

            clip.duration.set(2000);
            clip.position.set(new Position(0F, -53F, -13F, 180F, 32F));
            this.film.camera.addClip(clip);

            Films.playFilm(this.film, false);
        });
        this.then(40, () -> shot("world1"));
        this.then(100, () -> shot("world2"));
        this.then(1, () -> command("tp @a 0 -58.8 -4 0 8"));
        this.then(30, () -> shot("world3"));
        this.then(6, () -> shot("world4"));
        this.then(5, () -> Films.stopFilm("crowd_smoke"));

        this.then(10, () -> UIScreen.open(BBSModClient.getDashboard()));
        this.then(40, () ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            BBSModClient.getDashboard().setPanel(panel);
            panel.fill(this.film);
            panel.showPanel(panel.replayEditor);
            panel.replayEditor.setReplay(this.film.replays.getList().get(0));
        });
        this.then(20, () -> BBSModClient.getDashboard().getPanel(UIFilmPanel.class).setCursor(200));
        this.then(30, () -> shot("editor1"));
        this.then(1, () -> BBSModClient.getDashboard().getPanel(UIFilmPanel.class).togglePlayback());
        this.then(40, () -> shot("editor2"));
        this.then(1, () -> this.replay.form.set(this.scare()));
        this.then(1, () -> BBSModClient.getDashboard().getPanel(UIFilmPanel.class).getController().createEntities());
        this.then(40, () -> shot("panic"));
        this.then(1, () -> BBSModClient.getDashboard().getPanel(UIFilmPanel.class).togglePlayback());

        this.then(5, () ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            this.palette = UIFormPalette.open(panel, true, this.replay.form.get(), (form) -> {});
            this.palette.updatable();
            this.palette.editor.renderer.setRotation(20F, 35F);
            this.palette.editor.renderer.setDistance(28F);
        });
        this.then(60, () -> shot("form1"));
        this.then(1, () -> mouse("mousemove", "" + (885 + client.getWindow().getX()), "" + (613 + client.getWindow().getY())));
        this.then(10, () -> mouse("click", "1"));
        this.then(20, () -> shot("form_click"));
        this.then(1, () -> mouse("mousemove", "1500", "700"));
        this.then(1, () -> this.palette.editor.formsList.setIndex(0));
        this.then(1, () -> this.palette.editor.switchEditor(this.palette.editor.form));

        for (int i = 1; i < 3; i++)
        {
            int index = i;

            this.then(1, () -> this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(index)));
            this.then(20, () -> shot("form" + (index + 1)));
        }

        this.then(1, () -> this.palette.editor.formsList.setIndex(5));
        this.then(1, () -> this.palette.editor.switchEditor(this.palette.editor.formsList.getCurrentFirst().getForm()));
        this.then(20, () -> shot("form4"));
        this.then(1, () -> this.palette.exit());
        this.then(1, () -> this.palette.list.search.setText("crowd"));
        this.then(20, () -> shot("palette"));
        this.then(1, () -> this.palette.removeFromParent());

        /* Clicking a point */
        this.then(1, () -> this.show(createCrowd()));
        this.then(1, () -> panel().setCursor(239));
        this.then(1, () -> mouse("mousemove", "" + (809 + client.getWindow().getX()), "" + (325 + client.getWindow().getY())));
        this.then(20, () ->
        {
            shot("hover");
            System.out.println("[smoke] mouse " + client.mouse.getX() + " " + client.mouse.getY() + " window " + client.getWindow().getX() + " " + client.getWindow().getY() + " " + client.getWindow().getWidth() + "x" + client.getWindow().getHeight() + " entity " + panel().getController().getCurrentEntity() + " axes " + mchorse.bbs_mod.ui.framework.UIBaseMenu.shouldRenderAxes());
        });
        this.then(1, () -> mouse("click", "1"));
        this.then(20, () -> shot("click"));
        this.then(1, () -> mouse("mousemove", "1500", "700"));

        /* A model's own animations */
        this.then(1, () -> ((IdleClip) this.film.camera.get(0)).position.set(new Position(0F, -57.2F, -8F, 180F, 14F)));
        this.then(1, () -> this.show(this.createCitizens(false, false)));
        this.then(20, () -> panel().setCursor(400));
        this.then(20, () -> shot("citizens"));
        this.then(1, () -> panel().setCursor(150));
        this.then(5, () -> panel().togglePlayback());
        this.then(80, () -> panel().togglePlayback());
        this.then(1, () -> panel().setCursor(399));
        this.then(5, () -> panel().setCursor(400));
        this.then(20, () -> shot("citizens_again"));
        this.then(1, () -> this.show(this.createCitizens(true, false)));
        this.then(20, () -> shot("citizens_panic"));
        this.then(1, () -> this.show(this.createCitizens(false, true)));
        this.then(20, () -> shot("citizens_gather"));
        this.then(1, () ->
        {
            this.palette = UIFormPalette.open(panel(), true, this.replay.form.get(), (form) -> {});
            this.palette.updatable();
            this.palette.editor.renderer.setRotation(20F, 35F);
            this.palette.editor.renderer.setDistance(16F);
        });
        this.then(5, () -> this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(1)));
        this.then(40, () -> shot("citizens_form"));
        this.then(1, () -> this.palette.exit());
        this.then(1, () -> this.palette.removeFromParent());
        this.features();
    }

    /* What came with 0.3 */

    private void look(double x, double y, double z, float yaw, float pitch)
    {
        ((IdleClip) this.film.camera.get(0)).position.set(new Position((float) x, (float) y, (float) z, yaw, pitch));
    }

    /** Films from 0.1 have none of what was added since then. */
    private static CrowdForm createOld()
    {
        MapType data = new MapType();

        data.putString("id", "bbscrowd:crowd");
        data.putInt("crowd_count", 12);
        data.putBool("crowd_panic", false);
        data.putFloat("crowd_walk_speed", 2.5F);
        data.putInt("behavior", 0);
        data.putFloat("path_width", 4F);
        data.putInt("path_ends", 1);
        data.putBool("two_way", false);
        data.putInt("talk_group", 4);

        CrowdForm form = (CrowdForm) FormUtils.fromData(data);

        if (form.count.get() != 12 || form.direction.get() != 1 || form.pathEnds.get() != 1 || form.talkGroup.get() != 4 || form.pathWidth.get() != 4F || !form.takenOut.get().isEmpty()) throw new IllegalStateException("The old crowd is different now");

        return form;
    }

    private void extract(String name, Supplier<Form> form, int tick, int id)
    {
        this.then(1, () -> this.show(form.get()));
        this.then(1, () -> panel().replayEditor.setReplay(this.replay));
        this.then(5, () -> panel().setCursor(tick));
        this.then(25, () -> shot("extract_" + name + "_before"));
        this.then(1, () ->
        {
            StageRenderer<?, ?> renderer = CrowdFilms.find(panel().getController().editorController, this.replay);
            People people = (People) renderer;
            List<double[]> way = new ArrayList<>();
            int generation = -1;

            for (int i = 0; i <= 600; i++)
            {
                for (People.Person person : people.getPeople(renderer.getAct(i)))
                {
                    if (person.id() != id || i < tick && person.agent().hiddenUntil != 0) continue;
                    if (i == tick) generation = person.agent().generation;

                    way.add(new double[] {i, person.agent().generation, person.agent().x, person.agent().y, person.agent().z, person.agent().yaw});
                }
            }

            renderer.getAct(tick);

            int size = this.film.replays.getList().size();
            long start = System.nanoTime();
            Replay replay = NpcExtractor.extract(renderer, id, generation);

            if (replay == null || this.film.replays.getList().size() != size + 1) throw new IllegalStateException("Nobody was taken out");

            double off = 0D;
            double turn = 0D;

            for (double[] at : way)
            {
                if (at[1] != generation) continue;

                int t = (int) at[0];

                off = Math.max(off, Math.hypot(Math.hypot(replay.keyframes.x.interpolate(t) - at[2], replay.keyframes.y.interpolate(t) - at[3]), replay.keyframes.z.interpolate(t) - at[4]));
                turn = Math.max(turn, Math.abs(Math.IEEEremainder(replay.keyframes.bodyYaw.interpolate(t) - at[5], 360D)));
            }

            System.out.println(String.format("[smoke] took out %s of %s in %.0f ms: %d places, %d turns, %d animations, %.3f blocks and %.1f degrees off", replay.label.get(), name, (System.nanoTime() - start) / 1000000D, replay.keyframes.x.getKeyframes().size(), replay.keyframes.bodyYaw.getKeyframes().size(), countActions(replay), off, turn));

            if (off > 0.15D || turn > 8D) throw new IllegalStateException("It goes somewhere else on its own");
            if (people.getTakenOut() == null || ((Form) this.replay.form.get()).toData().asMap().getString("taken_out").isEmpty()) throw new IllegalStateException("It's still in there");

            panel().replayEditor.replaysList.replays.refreshReplayList();
            panel().replayEditor.setReplay(replay);
            panel().getController().createEntities();
        });
        this.then(5, () -> panel().setCursor(tick - 1));
        this.then(5, () -> panel().setCursor(tick));
        this.then(25, () -> shot("extract_" + name + "_after"));
        this.then(1, () ->
        {
            List<Replay> replays = this.film.replays.getList();

            this.film.replays.remove(replays.get(replays.size() - 1));
            panel().replayEditor.replaysList.replays.refreshReplayList();
            panel().replayEditor.setReplay(this.replay);
            panel().getController().createEntities();
        });
    }

    /** Villagers and the like have none. */
    private static int countActions(Replay replay)
    {
        var channel = replay.properties.getOrCreate(replay.form.get(), "actions");

        return channel == null ? 0 : channel.getKeyframes().size();
    }

    private static CrowdForm smaller(CrowdForm form, int count)
    {
        form.count.set(count);

        return form;
    }

    private static FightForm smaller(FightForm form, int count)
    {
        for (FightForm.Side side : form.sides) side.count.set(count);

        return form;
    }

    private void features()
    {
        this.then(1, SmokeTest::createOld);

        for (String preset : CrowdPresets.ALL) this.then(1, () -> check(CrowdPresets.create(preset)));
        for (String preset : CrowdPresets.TRAFFIC) this.then(1, () -> check(CrowdPresets.createAny(preset)));
        for (String preset : CrowdPresets.FIGHTS) this.then(1, () -> check(CrowdPresets.createAny(preset)));
        for (String preset : CrowdPresets.CHASES) this.then(1, () -> check(CrowdPresets.createAny(preset)));
        for (String preset : CrowdPresets.TALES) this.then(1, () -> check(CrowdPresets.createAny(preset)));

        this.then(1, () -> this.look(-7, -56.5, -8, 140F, 20F));
        this.extract("street", () -> smaller(CrowdPresets.create("street"), 14), 120, 5);
        this.extract("village", () -> smaller(CrowdPresets.create("village"), 10), 120, 3);
        this.extract("battle", () -> smaller(CrowdPresets.createFight("battle"), 6), 120, 2);

        this.extract("chase", () -> CrowdPresets.createChase("chase"), 100, 1002);
        this.extract("market", () -> smaller(CrowdPresets.create("market"), 10), 160, 3);
        this.extract("boss", () -> CrowdPresets.createFight("boss"), 120, 1000);

        /* The button, and a click */
        this.then(1, () -> this.look(-6, -57, -6, 135F, 16F));
        this.then(1, () -> this.show(smaller(CrowdPresets.create("audience"), 9)));
        this.then(1, () -> panel().replayEditor.setReplay(this.replay));
        this.then(5, () -> panel().setCursor(60));
        this.then(1, () -> ExtractTool.get(panel()).start(this.replay, null));
        this.then(5, () ->
        {
            /* Go through the picture until there is someone below the mouse */
            var area = panel().preview.getViewport();

            for (int i = 0; i < 400 && ExtractTool.get(panel()).find(area.x + area.w * (i % 20) / 20, area.y + area.h * (i / 20) / 20) == null; i++) this.found = i + 1;

            double scale = MinecraftClient.getInstance().getWindow().getWidth() / (double) panel().area.w;

            if (this.found >= 400) throw new IllegalStateException("Nobody to click");

            mouse("mousemove", "" + (int) ((area.x + area.w * (this.found % 20) / 20) * scale + MinecraftClient.getInstance().getWindow().getX()), "" + (int) ((area.y + area.h * (this.found / 20) / 20) * scale + MinecraftClient.getInstance().getWindow().getY()));
        });
        this.then(20, () -> shot("extract_hover"));
        this.then(1, () -> mouse("click", "1"));
        this.then(30, () ->
        {
            shot("extract_click");

            if (this.film.replays.getList().size() != 2) throw new IllegalStateException("The click did nothing");

            this.film.replays.remove(this.film.replays.getList().get(1));
            panel().replayEditor.replaysList.replays.refreshReplayList();
            panel().replayEditor.setReplay(this.replay);
        });

        /* Everything new with a shader pack or without one */
        this.then(1, () -> this.look(-9, -55.5, -9, 135F, 20F));

        for (String preset : List.of("shootout", "road", "brawl", "battle", "crossroads", "bus_stop", "accident", "chase", "pursuit", "evening", "market", "tavern", "farm", "country", "cavalry", "boss", "magic", "tavern_brawl", "aftermath"))
        {
            this.then(1, () -> this.show(CrowdPresets.createAny(preset)));
            this.then(5, () -> panel().setCursor(120));
            this.then(20, () -> panel().togglePlayback());
            this.then(30, () -> shot("new_" + preset));
            this.then(1, () -> panel().togglePlayback());
        }

        this.star();
    }

    /** Someone who walks through a crowd, and the panel to pick them with. */
    private void star()
    {
        this.then(1, () ->
        {
            CrowdForm form = CrowdPresets.create("fans");
            Replay hero = this.film.replays.addReplay();

            hero.form.set(model("player/steve"));
            hero.keyframes.x.insert(0F, -9D);
            hero.keyframes.x.insert(200F, 4D);
            hero.keyframes.y.insert(0F, -60D);
            hero.keyframes.z.insert(0F, 0D);
            this.show(form);
            panel().replayEditor.replaysList.replays.refreshReplayList();
            panel().replayEditor.setReplay(this.replay);
        });
        this.then(10, () -> panel().setCursor(180));
        this.then(30, () ->
        {
            shot("new_star");

            StageRenderer<?, ?> renderer = CrowdFilms.find(panel().getController().editorController, this.replay);
            People people = (People) renderer;
            int near = 0;
            double x = this.film.replays.getList().get(1).keyframes.x.interpolate(300);

            for (People.Person person : people.getPeople(renderer.getAct(300))) if (Math.hypot(person.agent().x - x, person.agent().z) < 6D) near += 1;

            System.out.println("[smoke] " + near + " around the star");

            if (near < 14) throw new IllegalStateException("Nobody comes to the star");
        });
        this.then(1, () -> command("weather rain"));
        this.then(1, () -> command("time set 16000"));
        this.then(60, () -> shot("new_rain"));
        this.then(1, () -> command("weather clear"));
        this.then(1, () -> command("time set noon"));
        this.then(1, () ->
        {
            this.palette = UIFormPalette.open(panel(), true, this.replay.form.get(), (form) -> {});
            this.palette.updatable();
        });
        this.then(30, () -> shot("new_panel"));
        this.then(1, () -> this.palette.exit());
        this.then(1, () -> this.palette.removeFromParent());
    }

    private int found;

    private static void check(Form form)
    {
        if (!form.toData().toString().equals(FormUtils.copy(form).toData().toString())) throw new IllegalStateException("Different after loading: " + form.name.get());
    }
}
