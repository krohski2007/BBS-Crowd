package krohski.bbscrowd.forms;

/** What crowds, traffic and fights have in common: they belong to the world, and may mind each other. */
public interface StageForm
{
    /** Whether it wants to know what the others in the film are up to. */
    public boolean isMingling();

    /** Whether it stands on the blocks of the world. */
    public boolean isOnGround();
}
