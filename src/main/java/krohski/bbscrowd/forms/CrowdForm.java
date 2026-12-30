package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdSimulation;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/**
 * A whole crowd as one form. Its routes and areas are body parts with a {@link CrowdPointForm} or
 * a {@link CrowdAreaForm}.
 */
public class CrowdForm extends Form
{
    /* Animatable. The prefix is there because BBS looks up the colours and names of tracks by it */
    public final ValueInt count = new ValueInt("crowd_count", 20, 0, CrowdSimulation.MAX_AGENTS);
    public final ValueBoolean run = new ValueBoolean("crowd_run", false);
    public final ValueBoolean gather = new ValueBoolean("crowd_gather", false);
    public final ValueBoolean panic = new ValueBoolean("crowd_panic", false);
    public final ValueFloat walkSpeed = new ValueFloat("crowd_walk_speed", 2F, 0F, 20F);
    public final ValueFloat runSpeed = new ValueFloat("crowd_run_speed", 5F, 0F, 40F);
    public final ValueFloat talkChance = new ValueFloat("crowd_talk_chance", 0.5F, 0F, 1F);
    public final ValueFloat stopChance = new ValueFloat("crowd_stop_chance", 0.3F, 0F, 1F);
    public final ValueFloat animationSpeed = new ValueFloat("crowd_animation_speed", 1F, 0F, 10F);

    /* Settings */
    public final CrowdVariants variants = new CrowdVariants("variants");
    public final ValueInt behavior = new ValueInt("behavior", CrowdInput.WALK, 0, 2);
    public final ValueInt seed = new ValueInt("seed", 0);
    public final ValueFloat speedVariation = new ValueFloat("speed_variation", 0.25F, 0F, 0.9F);
    public final ValueFloat spacing = new ValueFloat("spacing", 0.9F, 0F, 10F);
    public final ValueFloat radius = new ValueFloat("radius", 8F, 0.5F, 500F);

    /** In seconds */
    public final ValueFloat talkMin = new ValueFloat("talk_min", 3F, 0.5F, 600F);
    public final ValueFloat talkMax = new ValueFloat("talk_max", 8F, 0.5F, 600F);
    public final ValueInt talkGroup = new ValueInt("talk_group", 3, 2, 6);

    public final ValueBoolean pathCurved = new ValueBoolean("path_curved", true);
    public final ValueFloat pathWidth = new ValueFloat("path_width", 3F, 0F, 100F);
    public final ValueInt pathEnds = new ValueInt("path_ends", CrowdInput.END_TURN, 0, 2);
    public final ValueBoolean twoWay = new ValueBoolean("two_way", true);

    public final ValueBoolean ground = new ValueBoolean("ground", true);
    public final ValueFloat sizeVariation = new ValueFloat("size_variation", 0.06F, 0F, 0.9F);
    public final ValueBoolean shadows = new ValueBoolean("shadows", true);
    public final ValueFloat renderDistance = new ValueFloat("render_distance", 96F, 1F, 1000F);

    public CrowdForm()
    {
        this.add(this.count);
        this.add(this.run);
        this.add(this.gather);
        this.add(this.panic);
        this.add(this.walkSpeed);
        this.add(this.runSpeed);
        this.add(this.talkChance);
        this.add(this.stopChance);
        this.add(this.animationSpeed);

        this.addSetting(this.variants);
        this.addSetting(this.behavior);
        this.addSetting(this.seed);
        this.addSetting(this.speedVariation);
        this.addSetting(this.spacing);
        this.addSetting(this.radius);
        this.addSetting(this.talkMin);
        this.addSetting(this.talkMax);
        this.addSetting(this.talkGroup);
        this.addSetting(this.pathCurved);
        this.addSetting(this.pathWidth);
        this.addSetting(this.pathEnds);
        this.addSetting(this.twoWay);
        this.addSetting(this.ground);
        this.addSetting(this.sizeVariation);
        this.addSetting(this.shadows);
        this.addSetting(this.renderDistance);
    }

    private void addSetting(mchorse.bbs_mod.settings.values.base.BaseValue value)
    {
        value.invisible();

        this.add(value);
    }

    @Override
    public Icon getIcon()
    {
        return Icons.USER;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return "Crowd";
    }
}
