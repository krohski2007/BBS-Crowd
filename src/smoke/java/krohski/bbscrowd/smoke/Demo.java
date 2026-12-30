package krohski.bbscrowd.smoke;

import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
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
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIScreen;
import net.minecraft.client.MinecraftClient;

/** Films a small town and takes pictures of the editor, for the readme. */
public class Demo extends Script
{
    private static final String[] FOLK = {"farmer", "baker", "florist", "smith", "scholar", "traveler", "singer", "merchant", "nurse", "guard"};
    private static final int BLAST = 200;

    private Film film;
    private CrowdAreaForm danger;
    private UIFormPalette palette;

    private static UIFilmPanel panel()
    {
        return BBSModClient.getDashboard().getPanel(UIFilmPanel.class);
    }

    /* The cast */

    private static void addFolk(CrowdForm form)
    {
        for (String name : FOLK)
        {
            ModelForm model = new ModelForm();

            model.model.set("townsfolk/" + name);
            form.variants.addVariant().setForm(model);
        }
    }

    private static CrowdForm street(int count)
    {
        CrowdForm form = new CrowdForm();

        addFolk(form);
        form.count.set(count);
        form.talkChance.set(0.8F);
        form.pathWidth.set(8F);
        form.spacing.set(1.2F);
        form.seed.set(3);
        CrowdFormSection.addPart(form, new CrowdPointForm(), -43F, 0F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), -14F, 0.5F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), 14F, -0.5F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), 43F, 0F);

        return form;
    }

    private static CrowdForm square(int count)
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm bounds = new CrowdAreaForm();
        CrowdAreaForm stage = new CrowdAreaForm();
        CrowdAreaForm gather = new CrowdAreaForm();

        addFolk(form);
        form.count.set(count);
        form.behavior.set(CrowdInput.WANDER);
        form.talkChance.set(0.7F);
        form.seed.set(5);
        bounds.sizeX.set(17F);
        bounds.sizeZ.set(16F);
        stage.type.set(CrowdArea.AVOID);
        stage.sizeX.set(6F);
        stage.sizeZ.set(6F);
        gather.type.set(CrowdArea.GATHER);
        gather.sizeX.set(6F);
        gather.sizeZ.set(6F);
        CrowdFormSection.addPart(form, bounds, 0F, 13F);
        CrowdFormSection.addPart(form, stage, 0F, 16F);
        CrowdFormSection.addPart(form, gather, 0F, 16F);

        return form;
    }

    private CrowdAreaForm addDanger(CrowdForm form, float x, float z)
    {
        CrowdAreaForm area = new CrowdAreaForm();

        area.type.set(CrowdArea.DANGER);
        area.radius.set(14F);
        area.enabled.set(false);
        CrowdFormSection.addPart(form, area, x, z);

        return area;
    }

    /** Something of everything, close together: for the pictures of the form editor. */
    private static CrowdForm sample()
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm avoid = new CrowdAreaForm();
        CrowdAreaForm gather = new CrowdAreaForm();

        addFolk(form);
        form.count.set(26);
        form.pathWidth.set(4F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), -12F, -2F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), -5F, 4F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), 4F, -3F);
        CrowdFormSection.addPart(form, new CrowdPointForm(), 12F, 3F);
        avoid.type.set(CrowdArea.AVOID);
        avoid.sizeX.set(2F);
        avoid.sizeZ.set(2F);
        CrowdFormSection.addPart(form, avoid, -5F, 4F);
        gather.type.set(CrowdArea.GATHER);
        gather.sizeX.set(4F);
        gather.sizeZ.set(4F);
        CrowdFormSection.addPart(form, gather, 7F, -6F);

        return form;
    }

    /* The films */

    private void start(String id, int from, int to, Position... camera)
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
        Replay replay = this.film.replays.addReplay();

        replay.form.set(form);
        replay.keyframes.x.insert(0F, 0D);
        replay.keyframes.y.insert(0F, (double) Town.GROUND);
        replay.keyframes.z.insert(0F, 0D);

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
        this.start("street", 0, 400, new Position(-33F, -54.5F, 0F, 90F, 13F), new Position(-19F, -55.5F, 0F, 90F, 9F));
        this.add(street(110));
        this.add(square(18));
    }

    private void createPanic()
    {
        CrowdForm street = street(110);
        CrowdForm square = square(16);
        CrowdAreaForm second = this.addDanger(square, 1F, 0F);

        this.danger = this.addDanger(street, 1F, 0F);
        this.start("panic", 0, 340, new Position(-13F, -53F, 0F, 90F, 19F), new Position(-14.5F, -52.5F, 0F, 90F, 19F));

        Replay replay = this.add(street);
        Replay other = this.add(square);

        for (int tick : new int[] {0, BLAST})
        {
            key(replay, this.danger.enabled, tick, tick > 0);
            key(other, second.enabled, tick, tick > 0);
        }
    }

    private void createGather()
    {
        CrowdForm form = square(48);
        CrowdForm singer = new CrowdForm();
        ModelForm model = new ModelForm();

        this.start("gather", 0, 400, new Position(-1.5F, -53.5F, 2F, 180F, 24F), new Position(1.5F, -54F, 3.5F, 180F, 22F));

        Replay replay = this.add(form);

        for (int tick : new int[] {0, 190})
        {
            key(replay, form.gather, tick, tick > 0);
        }

        /* Someone to look at */
        model.model.set("townsfolk/singer");
        singer.variants.addVariant().setForm(model);
        singer.count.set(1);
        singer.behavior.set(CrowdInput.STAND);
        singer.radius.set(0.5F);

        Replay star = this.add(singer);

        star.keyframes.y.insert(0F, Town.GROUND + 1D);
        star.keyframes.z.insert(0F, 15.5D);
        star.keyframes.yaw.insert(0F, 180D);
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

    /** The editor, in one of the languages of the addon. */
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
        this.then(1, () ->
        {
            this.palette = UIFormPalette.open(panel(), true, sample(), (form) -> {});
            this.palette.updatable();
            this.palette.editor.renderer.setRotation(20F, 35F);
            this.palette.editor.renderer.setDistance(23F);
        });

        for (int i = 0; i < 3; i++)
        {
            int index = i;

            this.then(5, () -> this.palette.editor.editor.setPanel((UIFormPanel) this.palette.editor.editor.panels.get(index)));
            this.then(30, () -> shot("form" + index + "_" + language));
        }

        this.then(1, () -> this.palette.exit());
        this.then(1, () -> this.palette.list.search.setText("crowd"));
        this.then(20, () -> shot("list_" + language));
        this.then(1, () -> this.palette.removeFromParent());
    }

    @Override
    protected void plan()
    {
        this.then(60, () ->
        {
            MinecraftClient.getInstance().options.hudHidden = true;
            command("gamerule doDaylightCycle false");
            command("gamerule sendCommandFeedback false");
            command("gamerule commandModificationBlockLimit 100000");
            command("time set 4000");
            command("weather clear");
            command("gamemode spectator @a");
            command("tp @a 0 -45 4 0 90");
            skipTours();
            BBSSettings.videoWidth.set(1280);
            BBSSettings.videoHeight.set(720);
            BBSSettings.videoFrameRate.set(30);
            BBSSettings.videoExportFilenameFormat.set("{name}");
            BBSSettings.videoOpenFolderAfterExport.set(false);
            BBSSettings.videoPlaySoundAfterExport.set(false);
        });
        this.then(60, () -> new Town(Script::command).build());
        this.then(100, () -> UIScreen.open(BBSModClient.getDashboard()));
        this.then(40, () -> {});

        this.film("street", this::createStreet, 220, 370);
        this.film("gather", this::createGather, 160, 330);
        this.film("panic", this::createPanic, 160, 310);
        this.pictures("en_us");
        this.pictures("vi_vn");
    }
}
