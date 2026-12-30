package krohski.bbscrowd.forms;

import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/**
 * A point of a walking route. It is a body part of the crowd, which is what makes it selectable in
 * the viewport, movable with the gizmo and animatable, just like everything else in BBS.
 */
public class CrowdPointForm extends Form
{
    /** Points with the same number make up one route, in the order they are in the list. */
    public final ValueInt route = new ValueInt("route", 0, 0, 63);

    public CrowdPointForm()
    {
        this.route.invisible();

        this.add(this.route);
    }

    @Override
    public Icon getIcon()
    {
        return Icons.CURVES;
    }

    @Override
    protected String getDefaultDisplayName()
    {
        int number = 0;

        if (this.getParentForm() instanceof CrowdForm crowd)
        {
            for (BodyPart part : crowd.parts.getAllTyped())
            {
                if (part.getForm() instanceof CrowdPointForm point && point.route.get().equals(this.route.get()))
                {
                    number += 1;

                    if (point == this) break;
                }
            }
        }

        return "Route " + (this.route.get() + 1) + (number == 0 ? "" : " - " + number);
    }
}
