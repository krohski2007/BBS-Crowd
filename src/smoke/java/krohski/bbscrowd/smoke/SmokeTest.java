package krohski.bbscrowd.smoke;

import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.camera.clips.overwrite.IdleClip;
import mchorse.bbs_mod.camera.data.Position;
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
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Plays through the addon in a real game and takes pictures of it: {@code gradlew runSmoke}. */
public class SmokeTest implements ClientModInitializer
{
    private final List<Runnable> steps = new ArrayList<>();
    private final List<Integer> delays = new ArrayList<>();
    private int step = -1;
    private int wait = 40;

    private Film film;
    private Replay replay;
    private UIFormPalette palette;

    @Override
    public void onInitializeClient()
    {
        this.plan();

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, Runnable runnable)
    {
        this.delays.add(delay);
        this.steps.add(runnable);
    }

    private void tick(MinecraftClient client)
    {
        if (this.step == -1)
        {
            if (client.currentScreen instanceof TitleScreen && this.wait-- <= 0)
            {
                this.step = 0;
                this.wait = 0;
                client.createIntegratedServerLoader().createAndStart(
                    "smoke" + System.currentTimeMillis(),
                    new LevelInfo("Smoke", GameMode.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), DataConfiguration.SAFE_MODE),
                    new GeneratorOptions(1L, false, false),
                    (registries) -> registries.get(RegistryKeys.WORLD_PRESET).entryOf(WorldPresets.FLAT).value().createDimensionsRegistryHolder()
                );
            }

            return;
        }

        if (client.world == null || client.player == null || client.getServer() == null) return;

        this.wait += 1;

        if (this.step < this.steps.size() && this.wait >= this.delays.get(this.step))
        {
            this.wait = 0;

            try
            {
                this.steps.get(this.step).run();
                System.out.println("[smoke] step " + this.step + " done");
            }
            catch (Throwable e)
            {
                System.out.println("[smoke] FAILED at step " + this.step);
                e.printStackTrace(System.out);
            }

            this.step += 1;
        }
        else if (this.step >= this.steps.size() && this.wait > 20)
        {
            System.out.println("[smoke] finished");
            Runtime.getRuntime().halt(0);
        }
    }

    private static void command(String command)
    {
        MinecraftClient client = MinecraftClient.getInstance();

        client.getServer().execute(() -> client.getServer().getCommandManager().executeWithPrefix(client.getServer().getCommandSource(), command));
    }

    private static void shot(String name)
    {
        try (NativeImage image = ScreenshotRecorder.takeScreenshot(MinecraftClient.getInstance().getFramebuffer()))
        {
            File file = new File("shots/" + name + ".png");

            file.getParentFile().mkdirs();
            image.writeTo(file);
        }
        catch (Exception e)
        {
            e.printStackTrace(System.out);
        }
    }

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

    private void plan()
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
            mchorse.bbs_mod.BBSSettings.onboardingWelcomeSeen.set(true);
            mchorse.bbs_mod.BBSSettings.onboardingToursDone.set(new java.util.HashSet<>()
            {
                @Override
                public boolean contains(Object o)
                {
                    return true;
                }
            });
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
    }
}
