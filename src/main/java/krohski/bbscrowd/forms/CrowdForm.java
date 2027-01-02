package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.CrowdHall;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdSimulation;
import krohski.bbscrowd.sim.Fear;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.data.types.BaseType;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/**
 * A whole crowd as one form. Its routes and areas are body parts with a {@link CrowdPointForm} or
 * a {@link CrowdAreaForm}.
 */
public class CrowdForm extends Form implements StageForm
{
    /** One pixel after another is gone */
    public static final int FADE_NOISE = 0;
    /** All of it gets see-through */
    public static final int FADE_SMOOTH = 1;
    public static final int FADE_NONE = 2;

    /* Animatable. The prefix is there because BBS looks up the colours and names of tracks by it */
    public final ValueInt count = new ValueInt("crowd_count", 20, 0, CrowdSimulation.MAX_AGENTS);
    public final ValueBoolean run = new ValueBoolean("crowd_run", false);
    public final ValueBoolean gather = new ValueBoolean("crowd_gather", false);
    public final ValueBoolean panic = new ValueBoolean("crowd_panic", false);
    /** How many are in a hurry, how often people go home, and how often they say something */
    public final ValueFloat hurry = new ValueFloat("crowd_hurry", 0F, 0F, 1F);
    public final ValueFloat leaveChance = new ValueFloat("crowd_leave_chance", 0F, 0F, 1F);
    public final ValueFloat reactChance = new ValueFloat("crowd_react_chance", 0.35F, 0F, 1F);
    public final ValueFloat walkSpeed = new ValueFloat("crowd_walk_speed", 2F, 0F, 20F);
    public final ValueFloat runSpeed = new ValueFloat("crowd_run_speed", 5F, 0F, 40F);
    public final ValueFloat talkChance = new ValueFloat("crowd_talk_chance", 0.5F, 0F, 1F);
    public final ValueFloat stopChance = new ValueFloat("crowd_stop_chance", 0.3F, 0F, 1F);
    public final ValueFloat animationSpeed = new ValueFloat("crowd_animation_speed", 1F, 0F, 10F);

    /** How many of them are there at all; fewer and more people come and go on foot */
    public final ValueFloat density = new ValueFloat("crowd_density", 1F, 0F, 1F);
    /** Whether everyone gives up when they are afraid */
    public final ValueInt surrender = new ValueInt("crowd_surrender", Fear.RANDOM, 0, 1);

    /** Everyone comes to the star, or runs away from it */
    public final ValueBoolean surround = new ValueBoolean("crowd_surround", false);
    public final ValueBoolean flee = new ValueBoolean("crowd_flee", false);
    public final ValueBoolean rain = new ValueBoolean("crowd_rain", false);
    public final ValueBoolean night = new ValueBoolean("crowd_night", false);

    /** Everyone at the tables raises their mugs */
    public final ValueBoolean toast = new ValueBoolean("crowd_toast", false);
    /** How much they drink instead of talking */
    public final ValueFloat drink = new ValueFloat("crowd_drink", 0.25F, 0F, 1F);

    /* Settings */

    /** What they wear without looks of their own: 0 is the skin folder, 1 is from long ago */
    public final ValueInt outfit = new ValueInt("outfit", 0, 0, 1);
    /** 0 for those from before 0.5, which stay the way they are */
    public final ValueInt version = new ValueInt("version", 0, 0, 1);
    /** Uses the doors along the routes, without a marker for each of them */
    public final ValueBoolean autoDoors = new ValueBoolean("auto_doors", false);
    public final ValueString star = new ValueString("star", "");
    public final ValueBoolean starLook = new ValueBoolean("star_look", true);
    public final ValueFloat starRange = new ValueFloat("star_range", 12F, 1F, 200F);
    /** Off in films from before there was weather */
    public final ValueBoolean autoSky = new ValueBoolean("auto_sky", false);
    public final ValueFloat umbrellas = new ValueFloat("umbrellas", 0.55F, 0F, 1F);
    public final ValueFloat nightShare = new ValueFloat("night_share", 0.4F, 0F, 1F);
    public final ValueBoolean windows = new ValueBoolean("lit_windows", false);
    /** How many carry something, and what */
    public final ValueFloat items = new ValueFloat("items", 0F, 0F, 1F);
    public final ValueInt itemStyle = new ValueInt("item_style", 0, 0, 1);
    public final CrowdVariants variants = new CrowdVariants("variants");
    public final ValueInt behavior = new ValueInt("behavior", CrowdInput.WALK, 0, 5);
    /** The picture it has in lists */
    public final ValueString preset = new ValueString("preset", "");
    public final ValueInt mingle = new ValueInt("mingle", CrowdInput.MINGLE_OFF, 0, 2);
    public final ValueInt seed = new ValueInt("seed", 0);
    public final ValueFloat speedVariation = new ValueFloat("speed_variation", 0.25F, 0F, 0.9F);
    public final ValueFloat spacing = new ValueFloat("spacing", 0.9F, 0F, 10F);
    public final ValueFloat radius = new ValueFloat("radius", 8F, 0.5F, 500F);

    public final ValueInt contact = new ValueInt("contact", CrowdInput.DODGE, 0, 1);
    public final ValueFloat company = new ValueFloat("company", 0F, 0F, 1F);
    public final ValueBoolean talking = new ValueBoolean("talking", true);
    /** In seconds */
    public final ValueFloat talkMin = new ValueFloat("talk_min", 3F, 0.5F, 600F);
    public final ValueFloat talkMax = new ValueFloat("talk_max", 8F, 0.5F, 600F);
    public final ValueInt talkGroup = new ValueInt("talk_group", 3, 2, 6);

    public final ValueBoolean pathCurved = new ValueBoolean("path_curved", true);
    public final ValueFloat pathWidth = new ValueFloat("path_width", 3F, 0F, 100F);
    public final ValueInt pathEnds = new ValueInt("path_ends", CrowdInput.END_TURN, 0, 3);
    public final ValueInt direction = new ValueInt("direction", CrowdInput.BOTH_WAYS, 0, 2);
    public final ValueFloat switchChance = new ValueFloat("switch_chance", 0.35F, 0F, 1F);

    /** Seconds between two people in a line being served */
    public final ValueFloat queueTime = new ValueFloat("queue_time", 4F, 0F, 600F);
    public final ValueInt columns = new ValueInt("columns", 4, 1, 50);
    public final ValueFloat rowGap = new ValueFloat("row_gap", 1.4F, 0.4F, 20F);
    public final ValueInt hallSide = new ValueInt("hall_side", CrowdHall.BOTH_SIDES, 0, 3);
    public final ValueFloat walkers = new ValueFloat("walkers", 0.3F, 0F, 1F);
    public final ValueFloat aloneChance = new ValueFloat("alone_chance", 0.2F, 0F, 1F);

    public final ValueInt fadeStyle = new ValueInt("fade_style", FADE_NOISE, 0, 2);
    public final ValueFloat fadeTime = new ValueFloat("fade_time", 1.2F, 0.05F, 30F);

    public final ValueBoolean bubbles = new ValueBoolean("bubbles", false);
    /** What they say, one after another with a | in between; empty for the ones that come with the addon */
    public final ValueString phrases = new ValueString("phrases", "");

    public final ValueBoolean ground = new ValueBoolean("ground", true);
    public final ValueFloat sizeVariation = new ValueFloat("size_variation", 0.06F, 0F, 0.9F);
    public final ValueBoolean shadows = new ValueBoolean("shadows", true);
    public final ValueFloat renderDistance = new ValueFloat("render_distance", 96F, 1F, 1000F);
    /** Those who have a replay of their own by now. They are still there for everyone else, but they aren't drawn */
    public final ValueString takenOut = new ValueString("taken_out", "");
    public final ValueString extras = new ValueString("taken_out_replays", "");

    public CrowdForm()
    {
        this.add(this.count);
        this.add(this.run);
        this.add(this.gather);
        this.add(this.panic);
        this.add(this.hurry);
        this.add(this.leaveChance);
        this.add(this.reactChance);
        this.add(this.walkSpeed);
        this.add(this.runSpeed);
        this.add(this.talkChance);
        this.add(this.stopChance);
        this.add(this.animationSpeed);

        this.add(this.density);
        this.add(this.surrender);
        this.add(this.surround);
        this.add(this.flee);
        this.add(this.rain);
        this.add(this.night);

        this.add(this.toast);
        this.add(this.drink);
        this.addSetting(this.outfit);
        this.addSetting(this.version);
        this.addSetting(this.autoDoors);
        this.addSetting(this.star);
        this.addSetting(this.starLook);
        this.addSetting(this.starRange);
        this.addSetting(this.autoSky);
        this.addSetting(this.umbrellas);
        this.addSetting(this.nightShare);
        this.addSetting(this.windows);
        this.addSetting(this.items);
        this.addSetting(this.itemStyle);
        this.addSetting(this.variants);
        this.addSetting(this.behavior);
        this.addSetting(this.seed);
        this.addSetting(this.preset);
        this.addSetting(this.mingle);
        this.addSetting(this.contact);
        this.addSetting(this.company);
        this.addSetting(this.talking);
        this.addSetting(this.speedVariation);
        this.addSetting(this.spacing);
        this.addSetting(this.radius);
        this.addSetting(this.talkMin);
        this.addSetting(this.talkMax);
        this.addSetting(this.talkGroup);
        this.addSetting(this.pathCurved);
        this.addSetting(this.pathWidth);
        this.addSetting(this.pathEnds);
        this.addSetting(this.direction);
        this.addSetting(this.switchChance);
        this.addSetting(this.queueTime);
        this.addSetting(this.columns);
        this.addSetting(this.rowGap);
        this.addSetting(this.hallSide);
        this.addSetting(this.walkers);
        this.addSetting(this.aloneChance);
        this.addSetting(this.fadeStyle);
        this.addSetting(this.fadeTime);
        this.addSetting(this.bubbles);
        this.addSetting(this.phrases);
        this.addSetting(this.ground);
        this.addSetting(this.sizeVariation);
        this.addSetting(this.shadows);
        this.addSetting(this.renderDistance);
        this.addSetting(this.takenOut);
        this.addSetting(this.extras);
    }

    private void addSetting(mchorse.bbs_mod.settings.values.base.BaseValue value)
    {
        value.invisible();

        this.add(value);
    }

    @Override
    public void fromData(BaseType data)
    {
        super.fromData(data);

        /* How it was called in 0.1 */
        if (data.isMap() && data.asMap().has("two_way") && !data.asMap().has("direction") && !data.asMap().getBool("two_way"))
        {
            this.direction.set(CrowdInput.FORWARD);
        }
    }

    @Override
    public boolean isMingling()
    {
        return this.mingle.get() != CrowdInput.MINGLE_OFF;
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
        return Icons.USER;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return Names.getPreset(this.preset.get(), "Crowd");
    }
}
