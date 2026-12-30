package krohski.bbscrowd.sim;

/** What an NPC is doing, as far as its animation is concerned. */
public enum CrowdMode
{
    IDLE("idle", false), WALK("walk", true), RUN("run", true), TALK("talk", false), PANIC("panic", true), WATCH("watch", false), REACT("react", false), STROLL("walk_talk", true);

    /** The key its animation is stored under. */
    public final String id;
    public final boolean moving;

    CrowdMode(String id, boolean moving)
    {
        this.id = id;
        this.moving = moving;
    }
}
