package krohski.bbscrowd.sim;

import java.util.List;

/** What an NPC is doing, as far as its animation is concerned. */
public enum CrowdMode
{
    IDLE("idle", false), WALK("walk", true), RUN("run", true), TALK("talk", false), PANIC("panic", true), WATCH("watch", false), REACT("react", false), STROLL("walk_talk", true),

    /* Fighting. What these look like depends on the weapon */
    READY("ready", false), STEP("step", true), CHARGE("charge", true), CHEER("cheer", false), CROUCH("crouch", false), AIM("aim", false), FIRE("fire", false),
    ATTACK("attack", false, true), SHOOT("shoot", false, true), BLOCK("block", false, true), DODGE("dodge", false, true), HURT("hurt", false, true), FALL("fall", false, true), RISE("rise", false, true),

    /** Hands up */
    SURRENDER("surrender", false);

    public static final List<CrowdMode> PEOPLE = List.of(IDLE, WALK, RUN, TALK, PANIC, WATCH, REACT, STROLL);
    public static final List<CrowdMode> CHASERS = List.of(IDLE, RUN, PANIC, READY, AIM, SURRENDER);
    public static final List<CrowdMode> FIGHTERS = List.of(IDLE, READY, STEP, CHARGE, ATTACK, BLOCK, DODGE, HURT, FALL, RISE, CHEER, SHOOT, CROUCH, AIM, FIRE);

    /** The key its animation is stored under. */
    public final String id;
    public final boolean moving;
    /** Played once, and then it stays the way it ended */
    public final boolean once;

    CrowdMode(String id, boolean moving)
    {
        this(id, moving, false);
    }

    CrowdMode(String id, boolean moving, boolean once)
    {
        this.id = id;
        this.moving = moving;
        this.once = once;
    }
}
