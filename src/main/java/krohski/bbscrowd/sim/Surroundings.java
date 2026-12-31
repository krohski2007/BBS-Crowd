package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** What the others in a film take up, and what there is to notice about them. */
public class Surroundings
{
    public static final Surroundings NONE = new Surroundings();

    /** What takes up space */
    public final List<Obstacle> obstacles = new ArrayList<>();
    /** Something to look at, or to run away from */
    public final List<CrowdArea> areas = new ArrayList<>();
    /** Where to cross the road */
    public final List<Signal> signals = new ArrayList<>();

    public void add(Surroundings other)
    {
        this.obstacles.addAll(other.obstacles);
        this.areas.addAll(other.areas);
        this.signals.addAll(other.signals);
    }

    public boolean isEmpty()
    {
        return this.obstacles.isEmpty() && this.areas.isEmpty() && this.signals.isEmpty();
    }
}
