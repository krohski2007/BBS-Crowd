package krohski.bbscrowd.sim;

import java.util.List;

/** A timeline with nothing but crowds in it. */
public class CrowdTimeline extends Timeline
{
    private final List<CrowdAct> crowds;

    public CrowdTimeline()
    {
        this(1);
    }

    public CrowdTimeline(int size)
    {
        this(CrowdAct.create(size));
    }

    private CrowdTimeline(List<CrowdAct> crowds)
    {
        super(crowds);

        this.crowds = crowds;
    }

    public List<CrowdAgent> getAgents()
    {
        return this.getAgents(0);
    }

    public List<CrowdAgent> getAgents(int crowd)
    {
        return this.crowds.get(crowd).getAgents();
    }

    public ModeLog getLog(int crowd, int index)
    {
        return this.crowds.get(crowd).getLog(index);
    }
}
