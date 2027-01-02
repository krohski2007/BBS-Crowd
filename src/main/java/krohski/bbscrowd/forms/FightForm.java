package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.Fear;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.FightSimulation;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.List;

/** Two sides that go for each other. Where they start is up to two {@link FightSideForm}s. */
public class FightForm extends Form implements StageForm
{
    /** What fits the kind of fight it is */
    public static final int OUTFIT_AUTO = 0;
    public static final int OUTFIT_KNIGHT = 1;
    public static final int OUTFIT_GUNMAN = 2;
    /** Out of the skin folder */
    public static final int OUTFIT_PEOPLE = 3;
    /* From long ago, and from somewhere else */
    public static final int OUTFIT_FOLK = 4;
    public static final int OUTFIT_WIZARD = 5;
    public static final int OUTFIT_GOBLIN = 6;
    public static final int OUTFIT_ORC = 7;
    public static final int OUTFIT_SKELETON = 8;
    public static final String[] OUTFITS = {"auto", "knight", "gunman", "people", "folk", "wizard", "goblin", "orc", "skeleton"};

    /** What the big ones look like: the model, and its texture */
    public static final String[][] MONSTERS = {{"ogre", "ogre"}, {"ogre", "ogre_grey"}, {"ogre", "ogre_red"}, {"golem", "golem"}, {"golem", "golem_sand"}, {"golem", "golem_dark"}};
    public static final String[] MAGIC = {"mixed", "fire", "ice", "lightning", "help"};

    public static final String[] COLORS = {"red", "blue", "green", "yellow", "purple", "black", "white", "teal"};

    /** What is set for each of the two sides. */
    public static class Side
    {
        public final ValueInt count;
        public final ValueBoolean retreat;
        public final ValueInt weapon;
        public final ValueInt color;
        public final ValueInt outfit;
        /** How many are on horses or know magic */
        public final ValueFloat riders;
        public final ValueFloat mages;
        public final ValueInt magic;
        public final ValueInt bosses;
        public final ValueInt monster;

        private Side(String id, int count, int color)
        {
            this.count = new ValueInt("fight_count_" + id, count, 0, FightSimulation.MAX_FIGHTERS);
            this.retreat = new ValueBoolean("fight_retreat_" + id, false);
            this.weapon = new ValueInt("weapon_" + id, Weapon.MIXED, 0, Weapon.values().length);
            this.color = new ValueInt("color_" + id, color, 0, COLORS.length - 1);
            this.outfit = new ValueInt("outfit_" + id, OUTFIT_AUTO, 0, OUTFITS.length - 1);
            this.riders = new ValueFloat("riders_" + id, 0F, 0F, 1F);
            this.mages = new ValueFloat("mages_" + id, 0F, 0F, 1F);
            this.magic = new ValueInt("magic_" + id, 0, 0, MAGIC.length - 1);
            this.bosses = new ValueInt("bosses_" + id, 0, 0, 5);
            this.monster = new ValueInt("monster_" + id, 0, 0, MONSTERS.length - 1);
        }
    }

    public final Side[] sides = {new Side("a", 12, 0), new Side("b", 12, 1)};

    /* Animatable, together with the counts and the retreats */
    public final ValueBoolean fighting = new ValueBoolean("fight_start", true);
    public final ValueFloat pace = new ValueFloat("fight_pace", 0.5F, 0F, 1F);
    /** How likely it is that the police comes to end a brawl */
    public final ValueFloat police = new ValueFloat("fight_police", 0F, 0F, 1F);
    /** Whether everyone gives up when they are afraid, or when the police is there */
    public final ValueInt surrender = new ValueInt("fight_surrender", Fear.RANDOM, 0, 1);

    /** How much there is to see of what has happened here, from 0 to 1 */
    public final ValueFloat ruins = new ValueFloat("fight_ruins", 0F, 0F, 1F);

    /* Settings */
    /** 0 for those from before 0.5, which stay the way they are */
    public final ValueInt version = new ValueInt("version", 0, 0, 1);
    /** Whether a brawl falls apart into pairs */
    public final ValueBoolean spread = new ValueBoolean("fight_spread", false);
    /** Whether mugs and stools fly around in a brawl */
    public final ValueBoolean things = new ValueBoolean("fight_things", false);
    public final ValueString preset = new ValueString("preset", "");
    public final ValueInt style = new ValueInt("fight_style", FightInput.BATTLE, 0, 2);
    public final ValueInt outcome = new ValueInt("fight_outcome", FightInput.OPEN, 0, 3);
    public final ValueString star = new ValueString("star", "");
    /** Which side goes for the star: 0 for neither */
    public final ValueInt against = new ValueInt("fight_against", 0, 0, 2);
    public final ValueInt seed = new ValueInt("seed", 0);
    public final ValueBoolean mingle = new ValueBoolean("fight_mingle", false);
    public final CrowdVariants variants = new CrowdVariants("variants");
    public final ValueFloat width = new ValueFloat("fight_width", 12F, 1F, 200F);
    public final ValueFloat walkSpeed = new ValueFloat("walk_speed", 2.2F, 0.2F, 20F);
    public final ValueFloat runSpeed = new ValueFloat("run_speed", 5F, 0.5F, 40F);
    /** In seconds; 0 for as long as the film goes */
    public final ValueFloat bodyTime = new ValueFloat("body_time", 6F, 0F, 600F);
    public final ValueFloat warmup = new ValueFloat("warmup", 0F, 0F, 60F);
    public final ValueInt covers = new ValueInt("covers", 8, 0, 40);
    public final ValueBoolean weapons = new ValueBoolean("weapons", true);
    public final ValueBoolean effects = new ValueBoolean("fight_effects", true);

    public final ValueInt fadeStyle = new ValueInt("fade_style", CrowdForm.FADE_NOISE, 0, 2);
    public final ValueFloat fadeTime = new ValueFloat("fade_time", 1.2F, 0.05F, 30F);
    public final ValueBoolean ground = new ValueBoolean("ground", true);
    public final ValueFloat sizeVariation = new ValueFloat("size_variation", 0.05F, 0F, 0.9F);
    public final ValueBoolean shadows = new ValueBoolean("shadows", true);
    public final ValueFloat renderDistance = new ValueFloat("render_distance", 128F, 1F, 1000F);
    /** Those who have a replay of their own by now. They are still there for everyone else, but they aren't drawn */
    public final ValueString takenOut = new ValueString("taken_out", "");
    public final ValueString extras = new ValueString("taken_out_replays", "");

    public FightForm()
    {
        this.add(this.fighting);

        for (Side side : this.sides)
        {
            this.add(side.count);
            this.add(side.retreat);
        }

        this.add(this.pace);
        this.add(this.police);
        this.add(this.surrender);
        this.add(this.ruins);

        for (Side side : this.sides)
        {
            this.addSetting(side.weapon);
            this.addSetting(side.color);
            this.addSetting(side.outfit);
            this.addSetting(side.riders);
            this.addSetting(side.mages);
            this.addSetting(side.magic);
            this.addSetting(side.bosses);
            this.addSetting(side.monster);
        }

        for (BaseValue value : List.of(
            this.version, this.spread, this.things, this.star, this.against, this.preset, this.style, this.outcome, this.seed, this.mingle, this.variants, this.width, this.walkSpeed, this.runSpeed,
            this.bodyTime, this.warmup, this.covers, this.weapons, this.effects,
            this.fadeStyle, this.fadeTime, this.ground, this.sizeVariation, this.shadows, this.renderDistance, this.takenOut, this.extras
        ))
        {
            this.addSetting(value);
        }
    }

    private void addSetting(BaseValue value)
    {
        value.invisible();
        this.add(value);
    }

    /** What the people of a side wear. */
    public int getOutfit(int side)
    {
        int outfit = this.sides[side].outfit.get();

        if (outfit != OUTFIT_AUTO) return outfit;

        return switch (this.style.get())
        {
            case FightInput.BATTLE -> OUTFIT_KNIGHT;
            case FightInput.SHOOTOUT -> OUTFIT_GUNMAN;
            default -> OUTFIT_PEOPLE;
        };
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
        return false;
    }

    @Override
    public Icon getIcon()
    {
        return Icons.SKULL;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return Names.getPreset(this.preset.get(), "Fight");
    }
}
