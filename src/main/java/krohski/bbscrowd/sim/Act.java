package krohski.bbscrowd.sim;

import java.util.List;

/**
 * Something that is simulated along a film, one tick after another: a crowd, the traffic, a fight.
 *
 * @param <I> what it is told every tick
 */
public interface Act <I>
{
    /** What it is told next, for the others to know when they are ahead of it. */
    public default void tell(I input)
    {}

    /** What takes up space here, for the others to mind. */
    public default void addObstacles(List<Obstacle> out)
    {}

    /** What the others notice about it: something to look at, or to run away from. */
    public default void addAreas(List<CrowdArea> out)
    {}

    /** What the others take up, as it was a tick ago. Empty when it keeps to itself. */
    public default void meet(List<Obstacle> obstacles, List<CrowdArea> areas)
    {}

    /** Place everyone for the very first tick. */
    public void start(I input, Ground ground);

    /** Get from the previous tick into the given one. */
    public void step(int tick, I input, Ground ground);

    /** Write down what everyone is doing, which their animations are rebuilt from. */
    public void log(int tick);

    public void clear();

    /** A copy of the state that stays as it is. */
    public Object save();

    /** Go back to a state from {@link #save()}, which can be used again after that. */
    public void restore(Object state);
}
