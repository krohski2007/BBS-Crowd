package krohski.bbscrowd;

import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdDoorForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.FightSideForm;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.forms.TrafficSpotForm;
import mchorse.bbs_mod.api.BBSAddonMod;
import mchorse.bbs_mod.api.BBSApi;
import mchorse.bbs_mod.api.Subscribe;
import mchorse.bbs_mod.api.events.RegisterFormsEvent;
import mchorse.bbs_mod.api.events.RegisterSourcePacksEvent;
import mchorse.bbs_mod.resources.Link;

/** The half of the addon that both the client and the server have. */
public class BBSCrowd implements BBSAddonMod
{
    /** Saved in every film that has a crowd in it, so it can never change. */
    public static final String MOD_ID = "bbscrowd";

    @Subscribe
    public void onSourcePacks(RegisterSourcePacksEvent event)
    {
        BBSApi.requireVersion(MOD_ID, 2);

        event.registerAddon(MOD_ID, BBSCrowd.class);
    }

    @Subscribe
    public void onForms(RegisterFormsEvent event)
    {
        event.forms.register(new Link(MOD_ID, "crowd"), CrowdForm.class);
        event.forms.register(new Link(MOD_ID, "point"), CrowdPointForm.class);
        event.forms.register(new Link(MOD_ID, "area"), CrowdAreaForm.class);
        event.forms.register(new Link(MOD_ID, "door"), CrowdDoorForm.class);
        event.forms.register(new Link(MOD_ID, "place"), CrowdPlaceForm.class);
        event.forms.register(new Link(MOD_ID, "traffic"), TrafficForm.class);
        event.forms.register(new Link(MOD_ID, "fight"), FightForm.class);
        event.forms.register(new Link(MOD_ID, "side"), FightSideForm.class);
        event.forms.register(new Link(MOD_ID, "spot"), TrafficSpotForm.class);
        event.forms.register(new Link(MOD_ID, "chase"), ChaseForm.class);
    }
}
