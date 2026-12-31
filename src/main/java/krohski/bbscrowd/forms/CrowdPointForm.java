package krohski.bbscrowd.forms;

import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/**
 * A point of a walking route. It is a body part of the crowd or the traffic, which is what makes it selectable in
 * the viewport, movable with the gizmo and animatable, just like everything else in BBS.
 */
public class CrowdPointForm extends Form
{
    /** Points with the same number make up one route, in the order they are in the list. */
    public final ValueInt route = new ValueInt("route", 0, 0, 63);
    /** How likely someone who comes by stops here */
    public final ValueFloat stop = new ValueFloat("stop", 0F, 0F, 1F);

    public CrowdPointForm()
    {
        this.route.invisible();
        this.stop.invisible();

        this.add(this.route);
        this.add(this.stop);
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

        if (this.getParentForm() != null)
        {
            for (BodyPart part : this.getParentForm().parts.getAllTyped())
            {
                if (part.getForm() instanceof CrowdPointForm point && point.route.get().equals(this.route.get()))
                {
                    number += 1;

                    if (point == this) break;
                }
            }
        }

        return Names.get("route_name", "Route") + " " + (this.route.get() + 1) + (number == 0 ? "" : " - " + number);
    }
}
