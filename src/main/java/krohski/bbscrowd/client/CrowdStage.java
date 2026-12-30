package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdTimeline;

import java.util.List;

/** The crowds of a film that mind each other, and the timeline they share. */
public class CrowdStage
{
    public final List<CrowdFormRenderer> crowds;
    public final CrowdTimeline timeline;

    public CrowdStage(List<CrowdFormRenderer> crowds)
    {
        this.crowds = crowds;
        this.timeline = new CrowdTimeline(crowds.size());
    }
}
