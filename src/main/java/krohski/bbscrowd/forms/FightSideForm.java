package krohski.bbscrowd.forms;

import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/** Where one side of a fight starts. It gets dragged around like the points of a route. */
public class FightSideForm extends Form
{
    public final ValueInt side = new ValueInt("side", 0, 0, 1);

    public FightSideForm()
    {
        this.side.invisible();
        this.add(this.side);
    }

    @Override
    public Icon getIcon()
    {
        return Icons.SHARD;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return this.side.get() == 0 ? Names.get("fight_side.a", "Side A") : Names.get("fight_side.b", "Side B");
    }
}
