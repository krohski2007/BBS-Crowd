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
    SURRENDER("surrender", false),

    /* A brawl, see Brawl. What two of them do together is as long for one as for the other */
    ARGUE("argue", false), SHOVE("shove", false, true), STUMBLE("stumble", false, true), GRAB("grab", false, true), GRABBED("grabbed", false, true), THROW("throw", false, true), THROWN("thrown", false, true),
    HOLD("hold", false), HELD("held", false), HELD_HURT("held_hurt", false, true),

    /* Afraid of someone, and arrested */
    STARTLE("startle", false, true), SCARED("scared", false), BACK_OFF("scared_step", true), CUFF("cuff", false), CUFFED("cuffed", false), LED("led", true), ESCORT("escort", true), GUARD("guard", false),

    /* At a table, in front of a counter and behind it, see Residents */
    SIT("sit", false), SIT_TALK("sit_talk", false), SIT_DRINK("sit_drink", false, true), SIT_TOAST("sit_toast", false, true), MUG("mug", false), MUG_TALK("mug_talk", false), DRINK("drink", false, true), TOAST("toast", false, true),
    SELL("sell", false), HAWK("hawk", false), OFFER("offer", false, true), BUY("buy", false, true), BROWSE("browse", false), STRUM("strum", false),

    /* Waiting on people */
    TRAY_IDLE("tray_idle", false), TRAY("tray_walk", true), TRAY_EMPTY("tray_empty", true), TAKE_ORDER("take_order", false, true), LOAD("load", false, true), SERVE("serve", false, true),
    POUR("pour", false, true), WIPE("wipe", false), SIT_CALL("sit_call", false), CALL("call", false),

    /* On a horse, and all the other things that don't happen every day */
    RIDE("ride_horse", false), MOUNT("mount", false), MOUNT_HIT("mount_hit", false, true), TOSS("toss", false, true), FROZEN("frozen", false, true), ROAR("roar", false, true);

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
