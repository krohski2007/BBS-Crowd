package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** What everything that is simulated is told about the film around it. */
public class StageInput
{
    /** The ones it's all about */
    public final List<Star> stars = new ArrayList<>();
    public boolean rain;
    public boolean night;
}
