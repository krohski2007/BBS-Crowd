package krohski.bbscrowd.forms;

import mchorse.bbs_mod.settings.values.core.ValueString;

/** What crowds, traffic, fights and chases have in common: they belong to the world, and may mind each other. */
public interface StageForm
{
    /** Instead of a certain replay: everyone in the film who is played */
    public static final String EVERYONE = "*";

    /** Whether it wants to know what the others in the film are up to. */
    public boolean isMingling();

    /** Whether it stands on the blocks of the world. */
    public boolean isOnGround();

    /** The replay it reacts to by its id, {@link #EVERYONE}, or nothing. */
    public ValueString getStar();

    /** The ids of the replays that have been taken out of it, with commas in between. */
    public default String getExtras()
    {
        return "";
    }

    /** Whether it goes by the sky of the world for when it's night and when it rains. */
    public boolean isUnderSky();
}
