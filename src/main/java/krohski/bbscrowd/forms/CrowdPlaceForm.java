package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.Place;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/** A stall, a table or a bar, together with those who belong there. Part of a crowd, whose people come to buy. */
public class CrowdPlaceForm extends Form
{
    public static final String[] TYPES = {"stall", "table", "barrel", "bar", "campfire", "musician"};
    public static final String[] GOODS = {"auto", "fruit", "bread", "fish", "cloth", "pots", "arms", "potions"};

    public final ValueInt type = new ValueInt("type", Place.STALL, 0, TYPES.length - 1);
    /** What is for sale; 0 is up to the addon */
    public final ValueInt goods = new ValueInt("goods", 0, 0, Place.GOODS);
    /** How many of the seats are taken */
    public final ValueFloat people = new ValueFloat("people", 0.85F, 0F, 1F);

    /** Who bring to the tables what was ordered, for a bar */
    public final ValueInt waiters = new ValueInt("waiters", 1, 0, 3);

    public CrowdPlaceForm()
    {
        this.waiters.invisible();
        this.goods.invisible();
        this.type.invisible();
        this.people.invisible();
        this.add(this.type);
        this.add(this.goods);
        this.add(this.people);
        this.add(this.waiters);
    }

    @Override
    public Icon getIcon()
    {
        return Icons.BLOCK;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return Names.get("place." + TYPES[this.type.get()], "Place");
    }
}
