package krohski.bbscrowd.forms;

import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/** Where people come from and go to. It snaps to the closest door of the world, and does without one, too. */
public class CrowdDoorForm extends Form
{
    /** Opens for whoever walks through, but only on screen */
    public final ValueBoolean opens = new ValueBoolean("opens", true);

    public CrowdDoorForm()
    {
        this.opens.invisible();
        this.add(this.opens);
    }

    @Override
    public Icon getIcon()
    {
        return Icons.IN;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return Names.get("door", "Door");
    }
}
