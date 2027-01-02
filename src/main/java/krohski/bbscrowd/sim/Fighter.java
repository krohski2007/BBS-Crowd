package krohski.bbscrowd.sim;

/** Someone in a fight. Plain fields only, just like {@link CrowdAgent}. */
public class Fighter extends CrowdAgent
{
    public static final int NO_HIT = 0;
    public static final int HIT_BLOCKED = 1;
    public static final int HIT_LANDED = 2;

    public int side;
    public Weapon weapon = Weapon.FISTS;
    /** Which take of its animation, for blows and falls */
    public int take = -1;

    /** The number of the one it goes after on the other side, or -1 */
    public int foe = -1;
    public int refoe;
    /** Goes for the star */
    public boolean hunts;
    /** Busy with what it's doing until then */
    public int until;
    public int nextAttack;

    /* What is going to happen to it, so that it's in time with the blow */
    public CrowdMode reaction;
    public int reactAt;
    public int reactTake = -1;
    public int reactTo = -1;
    public int opponent = -1;
    /** When it was hit last, for a flash */
    public int hitTick = -100;
    public int hitKind;

    /* Thrown by a blow or by its own */
    public double pushX, pushZ;
    public int pushFrom, pushUntil;

    /* Together with somebody else, see Brawl */
    /** What the two of them do, and until when */
    public int bond;
    public int bondFrom, bondUntil;
    /** The side and the number of the other one */
    public int mateSide = -1, mate = -1;
    /** The one who decides about it */
    public boolean leads;
    /** Two against one: this is the second one */
    public boolean helper;
    /** For how long this one has nobody to fight with */
    public int idle;
    /** Has had enough */
    public boolean gaveUp;

    /* The police, see Raid */
    /** What it does about them */
    public int law;
    /** How far they are with it */
    public int arrest;
    public int arrestAt;
    public int officer = -1;
    public boolean escaped;

    public boolean down;
    public int downAt;
    public int falls;
    public boolean retreated;

    /* Behind cover */
    public int phase;
    public boolean covered;
    public boolean low;
    public double coverX, coverZ;
    public double peekX, peekZ;
    public int cycles;

    /* See Legion */
    /** On a horse, which goes this way, this fast */
    public boolean mounted;
    public double heading, gait;
    /** How many times the legs of the horse have gone around */
    public double gallop, prevGallop;
    /** The horse after its rider has fallen off */
    public double horseX, horseY, horseZ, horseSpeed;
    public double prevHorseX, prevHorseY, prevHorseZ;
    public float horseYaw, prevHorseYaw;
    public int horseUntil;
    /** As big as a house */
    public boolean boss;
    public int health;
    public boolean roared;
    /** In the air */
    public float hop, prevHop;
    public int hopFrom, hopUntil;
    public double hopBase, hopHigh;
    /** Gets up again after this fall */
    public boolean spared;
    /** Falls as soon as the ice is gone */
    public boolean doomed;
    /** When the blow came that turned it into ice */
    public int frozenAt = -1000;

    /* Magic, see Spell. Where it comes from and goes to is the same as with arrows */
    public int spell;
    public int chained;
    public double chainX, chainY, chainZ, chain2X, chain2Y, chain2Z;
    public int domeFrom, domeUntil;
    public double domeX, domeY, domeZ;
    public int domeHit = -1000;
    public double domeHitX, domeHitY, domeHitZ;

    /** What it throws in a brawl, counted from 1, and when it does that again */
    public int tossed;
    public int tossAt;

    /* The last bullet or arrow it sent off */
    public int shotTick = -1000;
    public int shotFlight = 1;
    public double shotX, shotY, shotZ;
    public double shotFromX, shotFromY, shotFromZ;
    public boolean shotHits;
    public int shotsLeft;
    public int nextShot;
}
