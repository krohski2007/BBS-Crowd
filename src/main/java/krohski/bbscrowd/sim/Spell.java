package krohski.bbscrowd.sim;

/** What comes out of a staff. */
public class Spell
{
    public static final int NONE = 0;
    public static final int FIRE = 1;
    public static final int ICE = 2;
    public static final int LIGHTNING = 3;
    /** Somebody who has fallen gets up again */
    public static final int HEAL = 4;
    /** A dome that stops arrows and other spells */
    public static final int SHIELD = 5;

    /** When it leaves the staff, and how long all of it takes */
    public static final int RELEASE = 16;
    public static final int LENGTH = 28;

    /** How far the blast of a fireball reaches, and how wide a dome is */
    public static final double BLAST = 2.4D;
    public static final double DOME = 3.1D;
    public static final int DOME_TICKS = 150;
    public static final int FROZEN = 56;

    private Spell()
    {}
}
