package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.Act;
import krohski.bbscrowd.sim.CrowdAct;
import krohski.bbscrowd.sim.Timeline;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Those who share a timeline: the ones of a film that mind each other, or just one that doesn't. */
public class Stage
{
    public final List<StageRenderer<?, ?>> members;
    public final Timeline timeline;

    private final List<Act<?>> acts = new ArrayList<>();

    public Stage(List<StageRenderer<?, ?>> members)
    {
        this.members = members;

        /* Crowds walk around each other, so they get to know each other from the start */
        int crowds = (int) members.stream().filter((member) -> member instanceof CrowdFormRenderer).count();
        Iterator<CrowdAct> next = CrowdAct.create(crowds).iterator();

        for (StageRenderer<?, ?> member : members)
        {
            this.acts.add(member instanceof CrowdFormRenderer ? next.next() : member.createAct());
        }

        this.timeline = new Timeline(this.acts);
    }

    public Act<?> getAct(StageRenderer<?, ?> member)
    {
        return this.acts.get(this.members.indexOf(member));
    }

    public void seek(int tick)
    {
        List<Timeline.Member> inputs = new ArrayList<>();

        for (StageRenderer<?, ?> member : this.members)
        {
            inputs.add(member.getMember());
        }

        this.timeline.seek(tick, inputs);
    }
}
