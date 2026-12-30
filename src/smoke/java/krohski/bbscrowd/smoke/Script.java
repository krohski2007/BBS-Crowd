package krohski.bbscrowd.smoke;

import mchorse.bbs_mod.BBSSettings;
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
import java.util.HashSet;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Makes a flat world and does one thing after another in it, then closes the game. */
public abstract class Script
{
    private record Step(int delay, BooleanSupplier until, Runnable action)
    {}

    private final List<Step> steps = new ArrayList<>();
    private int step = -1;
    private int wait = 40;

    protected Script()
    {
        this.plan();
    }

    protected abstract void plan();

    protected void everyTick()
    {}

    protected void then(int delay, Runnable action)
    {
        this.steps.add(new Step(delay, () -> true, action));
    }

    protected void when(BooleanSupplier until, Runnable action)
    {
        this.steps.add(new Step(10, until, action));
    }

    public void tick(MinecraftClient client)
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
        this.everyTick();

        if (this.step < this.steps.size())
        {
            Step step = this.steps.get(this.step);

            if (this.wait < step.delay() || !step.until().getAsBoolean()) return;

            this.wait = 0;

            try
            {
                step.action().run();
                System.out.println("[smoke] step " + this.step + " done");
            }
            catch (Throwable e)
            {
                System.out.println("[smoke] FAILED at step " + this.step);
                e.printStackTrace(System.out);
            }

            this.step += 1;
        }
        else if (this.wait > 20)
        {
            System.out.println("[smoke] finished");
            Runtime.getRuntime().halt(0);
        }
    }

    /** Nobody is there to close the welcome screen of BBS. */
    protected static void skipTours()
    {
        BBSSettings.onboardingWelcomeSeen.set(true);
        BBSSettings.onboardingToursDone.set(new HashSet<>()
        {
            @Override
            public boolean contains(Object o)
            {
                return true;
            }
        });
    }

    protected static void command(String command)
    {
        MinecraftClient client = MinecraftClient.getInstance();

        client.getServer().execute(() -> client.getServer().getCommandManager().executeWithPrefix(client.getServer().getCommandSource(), command));
    }

    protected static void shot(String name)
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
}
