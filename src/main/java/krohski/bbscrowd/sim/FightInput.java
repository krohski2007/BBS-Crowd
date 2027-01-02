package krohski.bbscrowd.sim;

import java.util.ArrayList;
import java.util.List;

/** Everything a fight is told for one tick. Distances are in blocks, speeds in blocks per second. */
public class FightInput extends StageInput
{
    /** Two armies with swords, spears and bows */
    public static final int BATTLE = 0;
    /** A few people with their bare hands */
    public static final int BRAWL = 1;
    /** Guns, and something to hide behind */
    public static final int SHOOTOUT = 2;

    /** Whoever falls is replaced, or gets up again */
    public static final int ENDLESS = 0;
    public static final int FIRST_WINS = 1;
    public static final int SECOND_WINS = 2;
    /** Until one side is gone, whichever that is */
    public static final int OPEN = 3;

    public static class Side
    {
        public double x, y, z;
        public int count = 10;
        /** 0 for a bit of everything, otherwise one more than the number of the {@link Weapon} */
        public int weapon = Weapon.MIXED;
        public boolean retreat;
        /** How many are on horses or know magic, from 0 to 1, and how many monsters there are */
        public double riders;
        public double mages;
        public int bosses;
        /** Which of the {@link Spell}s they know; 0 for a bit of everything */
        public int magic;
    }

    public int style;
    public int outcome;
    public long seed;
    /** They wait in formation until then */
    public boolean fighting = true;
    /** How often someone falls, from 0 to 1 */
    public double pace = 0.5D;
    /** How wide each side stands */
    public double width = 12D;
    public double walkSpeed = 2.2D;
    public double runSpeed = 5D;
    /** How long the fallen stay there; 0 for good */
    public int bodyTicks = 120;
    public int fadeTicks = 24;
    /** How long they have been fighting already when the film starts */
    public int warmup;
    /** Things to hide behind that come with the fight */
    public int covers;
    public boolean mingle;

    /** The new kind of brawl, which films from before 0.5 don't have */
    public boolean moves;
    /** Whether a brawl falls apart into pairs, or stays on one heap */
    public boolean spread;
    /** Whether mugs and stools fly through the air */
    public boolean things;
    /** What those do who are afraid or arrested, see {@link Fear} */
    public int surrender;
    /** How likely it is that the police comes, from 0 to 1 */
    public double police;
    /** The way the police takes, or null for the best one there is; it ends where the brawl is */
    public CrowdPath road;
    /** Where the police may come from */
    public final List<Door> doors = new ArrayList<>();

    /** Which side goes for the ones it's all about, from 1 to 2; 0 for neither */
    public int against;

    public final Side[] sides = {new Side(), new Side()};
    public final List<CrowdArea> areas = new ArrayList<>();
}
