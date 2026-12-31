package krohski.bbscrowd.forms;

import krohski.bbscrowd.sim.TrafficInput;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

/** Something that happens at one place of a road. A body part of the traffic, put next to the road or onto it. */
public class TrafficSpotForm extends Form
{
    /** One of the types in {@link TrafficInput} */
    public final ValueInt type = new ValueInt("type", TrafficInput.CROSSWALK, 0, 2);
    public final ValueBoolean enabled = new ValueBoolean("enabled", true);
    /** For stripes: whether there's a light. For stops: whether cars stop there as well */
    public final ValueBoolean light = new ValueBoolean("spot_light", true);
    public final ValueBoolean cars = new ValueBoolean("spot_cars", true);
    public final ValueInt people = new ValueInt("spot_people", 5, 0, 16);
    /** In seconds */
    public final ValueFloat time = new ValueFloat("spot_time", 4F, 0.5F, 60F);

    public TrafficSpotForm()
    {
        this.type.invisible();
        this.light.invisible();
        this.cars.invisible();
        this.people.invisible();
        this.time.invisible();

        this.add(this.type);
        this.add(this.enabled);
        this.add(this.light);
        this.add(this.cars);
        this.add(this.people);
        this.add(this.time);
    }

    @Override
    public Icon getIcon()
    {
        return switch (this.type.get())
        {
            case TrafficInput.STOP -> Icons.USER;
            case TrafficInput.CRASH -> Icons.EXCLAMATION;
            default -> Icons.LIST;
        };
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return switch (this.type.get())
        {
            case TrafficInput.STOP -> Names.get("spot.stop", "Stop");
            case TrafficInput.CRASH -> Names.get("spot.crash", "Accident");
            default -> Names.get("spot.crosswalk", "Crosswalk");
        };
    }
}
