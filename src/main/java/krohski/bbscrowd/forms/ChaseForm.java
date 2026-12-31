package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.ChaseInput;
import krohski.bbscrowd.sim.ChaseSimulation;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.List;

/** Someone runs away, and the police after them. The way is made of {@link CrowdPointForm}s, or it's the one a replay takes. */
public class ChaseForm extends Form implements StageForm
{
    /* Animatable */
    public final ValueBoolean running = new ValueBoolean("chase_start", true);
    public final ValueBoolean caught = new ValueBoolean("chase_caught", false);
    public final ValueFloat speed = new ValueFloat("chase_speed", 5F, 0F, 60F);
    public final ValueFloat gap = new ValueFloat("chase_gap", 5F, 1.5F, 60F);

    /* Settings */
    public final ValueString preset = new ValueString("preset", "");
    public final ValueInt seed = new ValueInt("seed", 0);
    public final ValueBoolean mingle = new ValueBoolean("chase_mingle", false);
    /** Who is run after; nobody for someone of its own */
    public final ValueString star = new ValueString("star", "");
    public final ValueInt runners = new ValueInt("chase_runners", 1, 1, ChaseSimulation.MAX_RUNNERS);
    public final ValueBoolean drives = new ValueBoolean("chase_drives", false);
    public final ValueInt cops = new ValueInt("chase_cops", 4, 0, ChaseSimulation.MAX_COPS);
    public final ValueInt cars = new ValueInt("chase_cars", 1, 0, ChaseSimulation.MAX_CARS);
    public final ValueInt ending = new ValueInt("chase_ending", ChaseInput.ESCAPE, 0, 1);
    /** How the cars stand when it's over: 0 is in line, which is how it was before 0.5 */
    public final ValueFloat scatter = new ValueFloat("chase_scatter", 0F, 0F, 1F);
    public final ValueBoolean guns = new ValueBoolean("chase_guns", true);
    public final ValueBoolean loop = new ValueBoolean("road_loop", false);
    public final ValueBoolean curved = new ValueBoolean("path_curved", true);
    /** What the ones who run and the police look like, when it's not up to the addon: side 1 and 2 */
    public final CrowdVariants variants = new CrowdVariants("variants");

    public final ValueBoolean autoSky = new ValueBoolean("auto_sky", true);
    public final ValueInt fadeStyle = new ValueInt("fade_style", CrowdForm.FADE_NOISE, 0, 2);
    public final ValueFloat fadeTime = new ValueFloat("fade_time", 1F, 0.05F, 30F);
    public final ValueBoolean ground = new ValueBoolean("ground", true);
    public final ValueFloat sizeVariation = new ValueFloat("size_variation", 0.04F, 0F, 0.9F);
    public final ValueBoolean shadows = new ValueBoolean("shadows", true);
    public final ValueFloat renderDistance = new ValueFloat("render_distance", 160F, 1F, 1000F);
    public final ValueString takenOut = new ValueString("taken_out", "");
    public final ValueString extras = new ValueString("taken_out_replays", "");

    public ChaseForm()
    {
        this.add(this.running);
        this.add(this.caught);
        this.add(this.speed);
        this.add(this.gap);

        for (BaseValue value : List.of(
            this.preset, this.seed, this.mingle, this.star, this.runners, this.drives, this.cops, this.cars, this.ending, this.scatter, this.guns, this.loop, this.curved, this.variants,
            this.autoSky, this.fadeStyle, this.fadeTime, this.ground, this.sizeVariation, this.shadows, this.renderDistance, this.takenOut, this.extras
        ))
        {
            value.invisible();
            this.add(value);
        }
    }

    @Override
    public boolean isMingling()
    {
        return this.mingle.get();
    }

    @Override
    public boolean isOnGround()
    {
        return this.ground.get();
    }

    @Override
    public ValueString getStar()
    {
        return this.star;
    }

    @Override
    public String getExtras()
    {
        return this.extras.get();
    }

    @Override
    public boolean isUnderSky()
    {
        return this.autoSky.get();
    }

    @Override
    public Icon getIcon()
    {
        return Icons.FORWARD;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return Names.getPreset(this.preset.get(), "Chase");
    }
}
