package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/** A box that tells the crowd something about a place. A body part of the crowd, like a route's point. */
public class CrowdAreaForm extends Form
{
    /** One of the types in {@link CrowdArea} */
    public final ValueInt type = new ValueInt("type", CrowdArea.BOUNDS, 0, 5);
    /** A circle, as wide as the size along X */
    public final ValueBoolean round = new ValueBoolean("round", false);
    public final ValueBoolean enabled = new ValueBoolean("enabled", true);
    public final ValueFloat sizeX = new ValueFloat("size_x", 10F, 0F, 1000F);
    public final ValueFloat sizeY = new ValueFloat("size_y", 2F, 0F, 1000F);
    public final ValueFloat sizeZ = new ValueFloat("size_z", 10F, 0F, 1000F);
    /** How far danger is noticed from */
    public final ValueFloat radius = new ValueFloat("radius", 8F, 0F, 1000F);

    /** The id of the replay it goes with; empty when it stays where it is */
    public final ValueString follow = new ValueString("follow", "");

    public CrowdAreaForm()
    {
        this.follow.invisible();
        this.type.invisible();
        this.round.invisible();
        this.sizeX.invisible();
        this.sizeY.invisible();
        this.sizeZ.invisible();

        this.add(this.type);
        this.add(this.round);
        this.add(this.enabled);
        this.add(this.sizeX);
        this.add(this.sizeY);
        this.add(this.sizeZ);
        this.add(this.radius);
        this.add(this.follow);
    }

    @Override
    public Icon getIcon()
    {
        return switch (this.type.get())
        {
            case CrowdArea.DANGER -> Icons.EXCLAMATION;
            case CrowdArea.FOCUS -> Icons.VISIBLE;
            case CrowdArea.FEAR -> Icons.SKULL;
            default -> this.round.get() ? Icons.SPHERE : Icons.OUTLINE;
        };
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return switch (this.type.get())
        {
            case CrowdArea.AVOID -> Names.get("area.avoid", "Avoid");
            case CrowdArea.GATHER -> Names.get("area.gather", "Gather");
            case CrowdArea.DANGER -> Names.get("area.danger", "Danger");
            case CrowdArea.FOCUS -> Names.get("area.focus", "Attention");
            case CrowdArea.FEAR -> Names.get("area.fear", "Fear");
            default -> Names.get("area.bounds", "Bounds");
        };
    }
}
