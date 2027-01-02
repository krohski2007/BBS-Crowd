package krohski.bbscrowd.sim;

/** What someone fights with, and how it is used. */
public enum Weapon
{
    FISTS("fists", "fists", 1.05D, 5, 12, 4), SWORD("sword", "blade", 1.6D, 7, 16, 3), AXE("axe", "heavy", 1.75D, 10, 22, 2), HAMMER("hammer", "heavy", 1.75D, 10, 22, 2), SPEAR("spear", "pole", 2.3D, 7, 16, 2),
    BOW("bow", "bow", 1.05D, 5, 12, 1), PISTOL("pistol", "pistol", 1.05D, 5, 12, 1), RIFLE("rifle", "rifle", 1.05D, 5, 12, 1),
    STAFF("staff", "staff", 1.7D, 7, 16, 1),
    /** Only for those who are big enough */
    CLUB("club", "giant", 3.4D, 18, 38, 3);

    public static final int MIXED = 0;

    public final String id;
    /** What the animations for holding it start with */
    public final String style;
    public final double reach;
    /** How many ticks into a blow it lands, and how many the whole of it takes */
    public final int contact;
    public final int length;
    /** How many different blows there are */
    public final int takes;

    Weapon(String id, String style, double reach, int contact, int length, int takes)
    {
        this.id = id;
        this.style = style;
        this.reach = reach;
        this.contact = contact;
        this.length = length;
        this.takes = takes;
    }

    /** Whether there is something to parry a blow with. */
    public boolean canBlock()
    {
        return this != BOW && this != PISTOL;
    }
}
