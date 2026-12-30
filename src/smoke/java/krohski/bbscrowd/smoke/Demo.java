package krohski.bbscrowd.smoke;

import krohski.bbscrowd.client.CrowdDownloads;
import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.client.CrowdSkins;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.api.client.editor.TrackCategory;
import mchorse.bbs_mod.camera.clips.overwrite.PathClip;
import mchorse.bbs_mod.camera.data.Position;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIScreen;
import net.minecraft.client.MinecraftClient;

import java.util.List;

/** Films a small town and takes pictures of the editor, for the readme. */
public class Demo extends Script
{
    private static final int BLAST = 200;

    private Film film;
    private CrowdAreaForm danger;
    private UIFormPalette palette;
    private boolean downloading;

    private static UIFilmPanel panel()
    {
        return BBSModClient.getDashboard().getPanel(UIFilmPanel.class);
    }

    /* The cast */

    private static void point(CrowdForm form, double x, double z)
    {
        CrowdFormSection.addPart(form, new CrowdPointForm(), (float) x, (float) z);
    }

    private static CrowdForm street(int count, float from, float to)
    {
        CrowdForm form = new CrowdForm();

        form.count.set(count);
        form.talkChance.set(0.6F);
        form.pathWidth.set(8F);
        form.spacing.set(1.1F);
        form.pathEnds.set(CrowdInput.END_FADE);
        form.company.set(0.35F);
        form.seed.set(3);
        point(form, from, 0F);
        point(form, from + (to - from) / 3F, 0.5F);
        point(form, from + (to - from) / 3F * 2F, -0.5F);
        point(form, to, 0F);

        return form;
    }

    private static CrowdForm square(int count)
    {
        CrowdForm form = new CrowdForm();

        form.count.set(count);
        form.behavior.set(CrowdInput.WANDER);
        form.talkChance.set(0.7F);
        form.seed.set(5);
        CrowdPresets.addArea(form, CrowdArea.BOUNDS, false, 17F, 0F, 13F);
        CrowdPresets.addArea(form, CrowdArea.AVOID, false, 6F, 0F, 16F);
        CrowdPresets.addArea(form, CrowdArea.GATHER, true, 9F, 0F, 16F);

        return form;
    }

    private static CrowdForm hall()
    {
        CrowdForm form = new CrowdForm();

        form.behavior.set(CrowdInput.HALL);
        form.count.set(26);
        form.pathWidth.set(5.4F);
        form.pathEnds.set(CrowdInput.END_FADE);
        form.company.set(0.6F);
        form.walkers.set(0.35F);
        form.seed.set(2);

        for (int x = -20; x <= 20; x += 8) point(form, x, Town.getHall(x) + 0.5D);

        return form;
    }

    /* The films */

    private void start(String id, int to, Position... camera)
    {
        PathClip clip = new PathClip();

        for (Position position : camera)
        {
            clip.points.add(position);
        }

        clip.duration.set(to);
        this.film = new Film();
        this.film.setId(id);
        this.film.camera.addClip(clip);
    }

    private Replay add(CrowdForm form)
    {
        return this.add(form, 0D, Town.GROUND, 0D);
    }

    private Replay add(CrowdForm form, double x, double y, double z)
    {
        Replay replay = this.film.replays.addReplay();

        replay.form.set(form);
        replay.keyframes.x.insert(0F, x);
        replay.keyframes.y.insert(0F, y);
        replay.keyframes.z.insert(0F, z);

        return replay;
    }

    @SuppressWarnings("unchecked")
    private static void key(Replay replay, BaseValue property, int tick, Object value)
    {
        replay.properties.getOrCreate(replay.form.get(), FormUtils.getPropertyPath(property)).insert(tick, value);
    }

    private void open()
    {
        UIFilmPanel panel = panel();

        BBSModClient.getDashboard().setPanel(panel);
        panel.fill(this.film);
        panel.showPanel(panel.replayEditor);
        panel.replayEditor.setReplay(this.film.replays.getList().get(0));
    }

    private void createStreet()
    {
        this.start("street", 400, new Position(-33F, -54.5F, 0F, 90F, 13F), new Position(-19F, -55.5F, 0F, 90F, 9F));

        CrowdForm street = street(100, -38F, 38F);
        CrowdForm square = square(18);

        street.mingle.set(CrowdInput.MINGLE_TALK);
        square.mingle.set(CrowdInput.MINGLE_TALK);
        this.add(street);
        this.add(square);
    }

    /** The end of a route, from close by. */
    private void createVanish()
    {
        this.start("vanish", 400, new Position(11.5F, -57.6F, 1.2F, 276F, 9F), new Position(10.8F, -57.7F, 1F, 274F, 8F));

        CrowdForm form = street(44, -24F, 6F);

        form.pathWidth.set(6F);
        form.fadeTime.set(1.5F);
        this.add(form);
    }

    private void createRush()
    {
        this.start("rush", 400, new Position(-9F, -57F, 0F, 90F, 13F), new Position(-7.5F, -57F, 0F, 90F, 13F));

        CrowdForm form = street(64, -30F, 34F);

        form.hurry.set(0.35F);
        form.contact.set(CrowdInput.BUMP);
        form.company.set(0F);
        form.talkChance.set(0.1F);
        form.bubbles.set(true);
        this.add(form);
    }

    private void createHall()
    {
        this.start("hall", 400, new Position(-20.5F, -57.2F, (float) Town.getHall(-20.5D) + 0.5F, 72F, 9F), new Position(-14F, -57.3F, (float) Town.getHall(-14D) + 0.5F, 88F, 9F));

        CrowdForm form = hall();

        form.bubbles.set(true);
        this.add(form);
    }

    private void createPanic()
    {
        CrowdForm street = street(100, -38F, 38F);
        CrowdForm square = square(16);
        CrowdAreaForm second = CrowdPresets.addArea(square, CrowdArea.DANGER, true, 4F, 1F, 0F);

        this.danger = CrowdPresets.addArea(street, CrowdArea.DANGER, true, 4F, 1F, 0F);
        this.start("panic", 340, new Position(-13F, -53F, 0F, 90F, 19F), new Position(-14.5F, -52.5F, 0F, 90F, 19F));

        Replay replay = this.add(street);
        Replay other = this.add(square);

        for (CrowdAreaForm area : new CrowdAreaForm[] {this.danger, second})
        {
            area.radius.set(14F);
            area.enabled.set(false);
            key(area == second ? other : replay, area.enabled, 0, false);
            key(area == second ? other : replay, area.enabled, BLAST, true);
        }
    }

    private void createGather()
    {
        CrowdForm form = square(46);

        this.start("gather", 400, new Position(-1.5F, -53.5F, 2F, 180F, 24F), new Position(1.5F, -54F, 3.5F, 180F, 22F));
        form.reactChance.set(0.6F);

        Replay replay = this.add(form);

        key(replay, form.gather, 0, false);
        key(replay, form.gather, 175, true);
        this.add(singer(), 0D, Town.GROUND + 1D, 15.5D);
    }

    /** Someone to look at. */
    private static CrowdForm singer()
    {
        CrowdForm singer = new CrowdForm();

        singer.count.set(1);
        singer.seed.set(8);
        singer.behavior.set(CrowdInput.STAND);
        singer.radius.set(0.5F);
        singer.reactChance.set(1F);
        CrowdPresets.addArea(singer, CrowdArea.FOCUS, true, 1F, 0F, -10F);

        return singer;
    }

    /** They stay where they are and only follow it with their eyes. */
    private void createAudience()
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm focus = CrowdPresets.addArea(form, CrowdArea.FOCUS, true, 1F, -9F, -7F);

        form.behavior.set(CrowdInput.STAND);
        form.count.set(26);
        form.radius.set(5F);
        form.reactChance.set(0.7F);
        form.bubbles.set(true);
        form.seed.set(4);
        focus.radius.set(40F);
        this.start("audience", 400, new Position(0F, -57.2F, 1F, 180F, 9F), new Position(0F, -57.2F, 1.6F, 180F, 9F));

        Replay replay = this.add(form, 0D, Town.GROUND, 9D);
        /* From the left to the right in front of them */
        BaseValue transform = ((mchorse.bbs_mod.forms.forms.BodyPart) focus.getParent()).transform;
        mchorse.bbs_mod.utils.pose.Transform there = new mchorse.bbs_mod.utils.pose.Transform();

        there.translate.set(9F, 1.6F, -7F);
        System.out.println("[smoke] focus at " + FormUtils.getPropertyPath(transform));
        focus.transform.get().translate.set(0F, 0F, 0F);

        mchorse.bbs_mod.utils.pose.Transform moved = new mchorse.bbs_mod.utils.pose.Transform();

        moved.translate.set(18F, 0F, 0F);
        key(replay, focus.transform, 200, new mchorse.bbs_mod.utils.pose.Transform());
        key(replay, focus.transform, 300, moved);
    }

    private void createQueue()
    {
        CrowdForm form = new CrowdForm();

        form.behavior.set(CrowdInput.QUEUE);
        form.count.set(13);
        form.queueTime.set(2.5F);
        form.reactChance.set(0.6F);
        form.seed.set(6);
        point(form, 1F, 6.5F);
        point(form, -4F, 9F);
        point(form, -6F, 12F);
        point(form, -9.4F, 12F);
        this.start("queue", 400, new Position(-2.5F, -56.4F, 17.8F, 322F, 16F), new Position(-3.3F, -56.4F, 17.5F, 322F, 16F));
        this.add(form);
    }

    private void createParade()
    {
        CrowdForm form = new CrowdForm();

        form.behavior.set(CrowdInput.PARADE);
        form.count.set(40);
        form.sizeVariation.set(0F);
        form.columns.set(4);
        form.spacing.set(1.2F);
        form.rowGap.set(1.6F);
        form.pathEnds.set(CrowdInput.END_FADE);
        point(form, 36F, 0F);
        point(form, 0F, 0F);
        point(form, -36F, 0F);
        this.start("parade", 460, new Position(-9F, -56.2F, 3.4F, 66F, 14F), new Position(-10F, -56F, 3.4F, 66F, 14F));
        this.add(form);
    }

    /** Presses the button that people press. */
    private void export(int from, int to)
    {
        BBSSettings.editorLoop.set(true);
        panel().cameraEditor.clips.loopMin = from;
        panel().cameraEditor.clips.loopMax = to;
        panel().setCursor(from);
        panel().preview.recordVideo.callback.accept(panel().preview.recordVideo);
    }

    private static boolean isFree()
    {
        return !panel().recorder.isExporting() && !panel().recorder.isRecording();
    }

    private void film(String name, Runnable create, int from, int to)
    {
        this.then(10, () ->
        {
            create.run();
            this.open();
        });
        this.then(20, () -> panel().setCursor(from));
        this.then(40, () -> shot("check_" + name));
        this.then(1, () -> this.export(from, to));
        this.when(Demo::isFree, () -> System.out.println("[smoke] filmed " + name));
    }

    @Override
    protected void everyTick()
    {
        if (this.film == null || !this.film.getId().equals("panic") || !panel().recorder.isRecording()) return;

        int tick = panel().getCursor() - BLAST;

        if (tick < 0 || tick > 70) return;

        if (tick < 3)
        {
            command("particle minecraft:explosion_emitter 1 -59 0 1.5 0.5 1.5 0 3 force");
            command("particle minecraft:lava 1 -59 0 1 0.5 1 0 40 force");
        }

        command("particle minecraft:campfire_signal_smoke 1 -59 0 0.8 0.2 0.8 0.01 4 force");
        command("particle minecraft:flame 1 -59.6 0 0.9 0.2 0.9 0.02 25 force");
        command("particle minecraft:large_smoke 1 -59 0 0.9 0.6 0.9 0.03 12 force");
    }

    /* The editor */

    private void edit(CrowdForm form, float distance)
    {
        this.palette = UIFormPalette.open(panel(), true, form, (picked) -> {});
        this.palette.updatable();
        this.palette.editor.renderer.setRotation(20F, 35F);
        this.palette.editor.renderer.setDistance(distance);
    }

    private void close()
    {
        this.palette.exit();
        this.palette.removeFromParent();
    }

    /** Something of everything, close together. */
    private static CrowdForm sample()
    {
        CrowdForm form = new CrowdForm();

        form.count.set(26);
        form.pathWidth.set(4F);
        form.seed.set(3);
        point(form, -12F, -2F);
        point(form, -5F, 4F);
        point(form, 4F, -3F);
        point(form, 12F, 3F);
        CrowdPresets.addArea(form, CrowdArea.AVOID, true, 2.4F, -5F, 4F);
        CrowdPresets.addArea(form, CrowdArea.GATHER, true, 4F, 7F, -6F);
        CrowdPresets.addArea(form, CrowdArea.FOCUS, true, 1F, -3F, -6F).radius.set(6F);

        return form;
    }

    private void pictures(String language)
    {
        this.then(5, () -> BBSSettings.language.set(language));
        this.then(5, () ->
        {
            this.createPanic();
            this.open();
            panel().setCursor(170);
        });
        this.then(40, () -> shot("film_" + language));
        this.then(1, () -> panel().replayEditor.selectBodyPart(FormUtils.getPath(this.danger)));
        this.then(1, () -> panel().setCursor(225));
        this.then(5, () -> panel().replayEditor.tabButtons.get(TrackCategory.FORM).clickItself());
        this.then(30, () -> shot("keyframes_" + language));
        this.then(1, () -> this.edit(sample(), 23F));

        for (int i = 0; i < 3; i++)
        {
            int index = i;

            this.then(5, () -> this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(index)));
            this.then(30, () -> shot("form" + index + "_" + language));
        }

        this.then(1, () -> this.palette.editor.formsList.setIndex(5));
        this.then(1, () -> this.palette.editor.switchEditor(this.palette.editor.formsList.getCurrentFirst().getForm()));
        this.then(20, () -> shot("area_" + language));
        this.then(1, () -> this.close());

        for (String preset : List.of("rush", "audience", "hall", "queue", "parade"))
        {
            this.then(1, () -> this.edit(CrowdPresets.create(preset), 19F));
            this.then(50, () -> shot("tab_" + preset + "_" + language));
            this.then(1, () -> this.close());
        }

        this.then(1, () ->
        {
            this.palette = UIFormPalette.open(panel(), false, null, (picked) -> {});
            this.palette.updatable();
        });
        this.then(5, () -> this.palette.list.search.setText("bbscrowd"));
        this.then(1, () -> this.palette.list.forms.scroll.setScroll(100000));
        this.then(20, () -> shot("list_" + language));
        this.then(1, () -> this.palette.removeFromParent());
    }

    @Override
    protected void plan()
    {
        this.then(60, () ->
        {
            MinecraftClient.getInstance().options.hudHidden = true;
            MinecraftClient.getInstance().options.getGamma().setValue(1D);
            command("gamerule doDaylightCycle false");
            command("gamerule sendCommandFeedback false");
            command("gamerule commandModificationBlockLimit 100000");
            command("time set 4000");
            command("weather clear");
            command("gamemode spectator @a");
            command("tp @a 0 -45 -8 0 90");
            skipTours();
            BBSSettings.videoWidth.set(1280);
            BBSSettings.videoHeight.set(720);
            BBSSettings.videoFrameRate.set(30);
            BBSSettings.videoExportFilenameFormat.set("{name}");
            BBSSettings.videoOpenFolderAfterExport.set(false);
            BBSSettings.videoPlaySoundAfterExport.set(false);
            System.out.println("[smoke] skins: " + CrowdSkins.count(CrowdVariant.SKINS_WIDE) + " wide, " + CrowdSkins.count(CrowdVariant.SKINS_SLIM) + " slim");
        });
        this.then(60, () -> new Town(Script::command).build());
        this.then(100, () -> UIScreen.open(BBSModClient.getDashboard()));
        this.then(40, () -> {});

        String only = System.getProperty("bbscrowd.scenes", "");

        this.scene(only, "vanish", this::createVanish, 220, 340);
        this.scene(only, "rush", this::createRush, 160, 290);
        this.scene(only, "hall", this::createHall, 160, 300);
        this.scene(only, "audience", this::createAudience, 180, 320);
        this.scene(only, "queue", this::createQueue, 160, 290);
        this.scene(only, "parade", this::createParade, 330, 430);
        this.scene(only, "street", this::createStreet, 220, 370);
        this.scene(only, "gather", this::createGather, 150, 320);
        this.scene(only, "panic", this::createPanic, 160, 310);

        this.pictures("en_us");
        this.pictures("vi_vn");

        /* What the skins that can be downloaded look like depends on the day, so they aren't in the films */
        this.then(1, () ->
        {
            this.downloading = true;
            CrowdDownloads.downloadPlayers(List.of("Notch", "jeb_"), (count, error) ->
            {
                System.out.println("[smoke] players: " + count + " " + error);
                CrowdDownloads.downloadRandom(12, (more, problem) ->
                {
                    System.out.println("[smoke] random: " + more + " " + problem);
                    this.downloading = false;
                });
            });
        });
        this.when(() -> !this.downloading, () -> {});
        this.then(60, () -> System.out.println("[smoke] skins: " + CrowdSkins.count(CrowdVariant.SKINS_WIDE) + " wide, " + CrowdSkins.count(CrowdVariant.SKINS_SLIM) + " slim"));
    }

    private void scene(String only, String name, Runnable create, int from, int to)
    {
        if (only.isEmpty() || List.of(only.split(",")).contains(name)) this.film(name, create, from, to);
    }
}
