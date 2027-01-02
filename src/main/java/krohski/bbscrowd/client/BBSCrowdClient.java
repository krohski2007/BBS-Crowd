package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.client.ui.UIChaseForm;
import krohski.bbscrowd.client.ui.UICrowdAreaForm;
import krohski.bbscrowd.client.ui.UICrowdDoorForm;
import krohski.bbscrowd.client.ui.UICrowdForm;
import krohski.bbscrowd.client.ui.UICrowdPlaceForm;
import krohski.bbscrowd.client.ui.UICrowdPointForm;
import krohski.bbscrowd.client.ui.UIFightForm;
import krohski.bbscrowd.client.ui.UIFightSideForm;
import krohski.bbscrowd.client.ui.UITrafficForm;
import krohski.bbscrowd.client.ui.UITrafficSpotForm;
import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdDoorForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.FightSideForm;
import krohski.bbscrowd.forms.Names;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.forms.TrafficSpotForm;
import mchorse.bbs_mod.api.BBSAddonMod;
import mchorse.bbs_mod.api.Subscribe;
import mchorse.bbs_mod.api.client.editor.TrackCategory;
import mchorse.bbs_mod.api.client.events.BBSClientReadyEvent;
import mchorse.bbs_mod.api.client.events.RegisterFilmToolsEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormEditorsEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormRenderersEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormSectionsEvent;
import mchorse.bbs_mod.api.client.events.RegisterL10nEvent;
import mchorse.bbs_mod.api.client.events.RegisterReplayActionsEvent;
import mchorse.bbs_mod.api.client.events.RegisterTrackCategoriesEvent;
import mchorse.bbs_mod.api.client.events.RegisterTrackStylesEvent;
import mchorse.bbs_mod.film.replays.tracks.TrackKind;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.colors.Colors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class BBSCrowdClient implements BBSAddonMod
{
    @Subscribe
    public void onL10n(RegisterL10nEvent event)
    {
        event.l10n.registerOne((lang) -> new Link(BBSCrowd.MOD_ID, "strings/" + (lang.equals("vi_vn") ? lang : "en_us") + ".json"));
        Names.lookup = (key) -> CrowdKeys.lang(key).get();
    }

    @Subscribe
    public void onRenderers(RegisterFormRenderersEvent event)
    {
        event.register(CrowdForm.class, CrowdFormRenderer::new);
        event.register(CrowdPointForm.class, CrowdPointRenderer::new);
        event.register(CrowdAreaForm.class, CrowdAreaRenderer::new);
        event.register(CrowdDoorForm.class, CrowdDoorRenderer::new);
        event.register(CrowdPlaceForm.class, CrowdPlaceRenderer::new);
        event.register(TrafficForm.class, TrafficFormRenderer::new);
        event.register(FightForm.class, FightFormRenderer::new);
        event.register(FightSideForm.class, FightSideRenderer::new);
        event.register(TrafficSpotForm.class, TrafficSpotRenderer::new);
        event.register(ChaseForm.class, ChaseFormRenderer::new);
    }

    @Subscribe
    public void onEditors(RegisterFormEditorsEvent event)
    {
        event.register(CrowdForm.class, UICrowdForm::new);
        event.register(CrowdPointForm.class, UICrowdPointForm::new);
        event.register(CrowdAreaForm.class, UICrowdAreaForm::new);
        event.register(CrowdDoorForm.class, UICrowdDoorForm::new);
        event.register(CrowdPlaceForm.class, UICrowdPlaceForm::new);
        event.register(TrafficForm.class, UITrafficForm::new);
        event.register(FightForm.class, UIFightForm::new);
        event.register(FightSideForm.class, UIFightSideForm::new);
        event.register(TrafficSpotForm.class, UITrafficSpotForm::new);
        event.register(ChaseForm.class, UIChaseForm::new);
    }

    @Subscribe
    public void onSections(RegisterFormSectionsEvent event)
    {
        CrowdModels.setup();
        event.register(CrowdFormSection::new);
    }

    @Subscribe
    public void onTrackStyles(RegisterTrackStylesEvent event)
    {
        event.register("crowd_count", Icons.USER, Colors.CYAN, CrowdKeys.lang("count"));
        event.register("crowd_run", Icons.FORWARD, Colors.GREEN, CrowdKeys.lang("run"));
        event.register("crowd_hurry", Icons.FORWARD, Colors.ORANGE, CrowdKeys.lang("hurry"));
        event.register("crowd_leave_chance", Icons.INVISIBLE, Colors.PINK, CrowdKeys.lang("leave_chance"));
        event.register("crowd_react_chance", Icons.BUBBLE, Colors.YELLOW, CrowdKeys.lang("react_chance"));
        event.register("crowd_gather", Icons.LOOKING, Colors.YELLOW, CrowdKeys.lang("gather"));
        event.register("crowd_panic", Icons.EXCLAMATION, Colors.RED, CrowdKeys.lang("panic"));
        event.register("crowd_walk_speed", Icons.PLAY, Colors.GREEN, CrowdKeys.lang("walk_speed"));
        event.register("crowd_run_speed", Icons.FORWARD, Colors.GREEN, CrowdKeys.lang("run_speed"));
        event.register("crowd_talk_chance", Icons.BUBBLE, Colors.CYAN, CrowdKeys.lang("talk_chance"));
        event.register("crowd_stop_chance", Icons.PAUSE, Colors.CYAN, CrowdKeys.lang("stop_chance"));
        event.register("crowd_animation_speed", Icons.TIME, Colors.MAGENTA, CrowdKeys.lang("animation_speed"));

        event.register("crowd_density", Icons.EXCHANGE, Colors.CYAN, CrowdKeys.lang("density"));
        event.register("crowd_surrender", Icons.LIKE, Colors.ORANGE, CrowdKeys.lang("surrender"));
        event.register("crowd_toast", Icons.FAVORITE, Colors.YELLOW, CrowdKeys.lang("toast"));
        event.register("crowd_drink", Icons.DROP, Colors.ORANGE, CrowdKeys.lang("drink"));
        event.register("crowd_surround", Icons.FAVORITE, Colors.PINK, CrowdKeys.lang("surround"));
        event.register("crowd_flee", Icons.EXCLAMATION, Colors.ORANGE, CrowdKeys.lang("flee"));
        event.register("crowd_rain", Icons.DROP, Colors.BLUE, CrowdKeys.lang("rain"));
        event.register("crowd_night", Icons.LIGHT, Colors.MAGENTA, CrowdKeys.lang("night"));

        event.register("traffic_count", Icons.EXCHANGE, Colors.CYAN, CrowdKeys.lang("traffic_count"));
        event.register("traffic_speed", Icons.FORWARD, Colors.GREEN, CrowdKeys.lang("traffic_speed"));
        event.register("traffic_stop", Icons.STOP, Colors.RED, CrowdKeys.lang("traffic_stop"));

        event.register("traffic_rain", Icons.DROP, Colors.BLUE, CrowdKeys.lang("rain"));
        event.register("traffic_night", Icons.LIGHT, Colors.MAGENTA, CrowdKeys.lang("night"));

        event.register("chase_start", Icons.PLAY, Colors.GREEN, CrowdKeys.lang("chase_start"));
        event.register("chase_caught", Icons.LOCKED, Colors.RED, CrowdKeys.lang("chase_caught"));
        event.register("chase_speed", Icons.FORWARD, Colors.GREEN, CrowdKeys.lang("chase_speed"));
        event.register("chase_gap", Icons.HORIZONTAL, Colors.YELLOW, CrowdKeys.lang("chase_gap"));

        event.register("fight_start", Icons.SKULL, Colors.RED, CrowdKeys.lang("fight_start"));
        event.register("fight_count_a", Icons.USER, Colors.CYAN, CrowdKeys.lang("fight_count_a"));
        event.register("fight_count_b", Icons.USER, Colors.ORANGE, CrowdKeys.lang("fight_count_b"));
        event.register("fight_retreat_a", Icons.BACKWARD, Colors.CYAN, CrowdKeys.lang("fight_retreat_a"));
        event.register("fight_retreat_b", Icons.BACKWARD, Colors.ORANGE, CrowdKeys.lang("fight_retreat_b"));
        event.register("fight_police", Icons.EXCLAMATION, Colors.BLUE, CrowdKeys.lang("fight_police"));
        event.register("fight_surrender", Icons.LIKE, Colors.ORANGE, CrowdKeys.lang("surrender"));
        event.register("fight_ruins", Icons.LIGHT, Colors.ORANGE, CrowdKeys.lang("fight_ruins"));
        event.register("fight_pace", Icons.TIME, Colors.YELLOW, CrowdKeys.lang("fight_pace"));
    }

    @Subscribe
    public void onTrackCategories(RegisterTrackCategoriesEvent event)
    {
        register(event, "crowd", Icons.USER, "title", "tracks");
        register(event, "traffic", Icons.EXCHANGE, "traffic", "traffic.tracks");
        register(event, "fight", Icons.SKULL, "fight", "fight.tracks");
        register(event, "chase", Icons.FORWARD, "chase", "chase.tracks");
    }

    private static void register(RegisterTrackCategoriesEvent event, String id, Icon icon, String title, String tooltip)
    {
        event.register(
            new TrackCategory(BBSCrowd.MOD_ID + ":" + id, icon, CrowdKeys.lang(title), CrowdKeys.lang(tooltip)),
            (track, owned) -> owned && track.kind() == TrackKind.PROPERTY && track.formPath().isEmpty() && track.subject().startsWith(id + "_")
        );
    }

    @Subscribe
    public void onTools(RegisterFilmToolsEvent event)
    {
        event.register(ExtractTool::new);
    }

    @Subscribe
    public void onReplayActions(RegisterReplayActionsEvent event)
    {
        event.register(ExtractTool::createButton);
    }

    @Subscribe
    public void onReady(BBSClientReadyEvent event)
    {
        CrowdModels.setup();
        CrowdFilms.setup();
        ClientTickEvents.END_CLIENT_TICK.register((client) -> Doorways.tick());
    }
}
