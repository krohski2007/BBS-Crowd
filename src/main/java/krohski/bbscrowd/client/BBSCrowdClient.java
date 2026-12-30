package krohski.bbscrowd.client;

import krohski.bbscrowd.BBSCrowd;
import krohski.bbscrowd.client.ui.UICrowdAreaForm;
import krohski.bbscrowd.client.ui.UICrowdForm;
import krohski.bbscrowd.client.ui.UICrowdPointForm;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import mchorse.bbs_mod.api.BBSAddonMod;
import mchorse.bbs_mod.api.Subscribe;
import mchorse.bbs_mod.api.client.editor.TrackCategory;
import mchorse.bbs_mod.api.client.events.BBSClientReadyEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormEditorsEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormRenderersEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormSectionsEvent;
import mchorse.bbs_mod.api.client.events.RegisterL10nEvent;
import mchorse.bbs_mod.api.client.events.RegisterTrackCategoriesEvent;
import mchorse.bbs_mod.api.client.events.RegisterTrackStylesEvent;
import mchorse.bbs_mod.film.replays.tracks.TrackKind;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.colors.Colors;

public class BBSCrowdClient implements BBSAddonMod
{
    @Subscribe
    public void onL10n(RegisterL10nEvent event)
    {
        event.l10n.registerOne((lang) -> new Link(BBSCrowd.MOD_ID, "strings/" + (lang.equals("vi_vn") ? lang : "en_us") + ".json"));
    }

    @Subscribe
    public void onRenderers(RegisterFormRenderersEvent event)
    {
        event.register(CrowdForm.class, CrowdFormRenderer::new);
        event.register(CrowdPointForm.class, CrowdPointRenderer::new);
        event.register(CrowdAreaForm.class, CrowdAreaRenderer::new);
    }

    @Subscribe
    public void onEditors(RegisterFormEditorsEvent event)
    {
        event.register(CrowdForm.class, UICrowdForm::new);
        event.register(CrowdPointForm.class, UICrowdPointForm::new);
        event.register(CrowdAreaForm.class, UICrowdAreaForm::new);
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
    }

    @Subscribe
    public void onTrackCategories(RegisterTrackCategoriesEvent event)
    {
        event.register(
            new TrackCategory(BBSCrowd.MOD_ID + ":crowd", Icons.USER, CrowdKeys.lang("title"), CrowdKeys.lang("tracks")),
            (track, owned) -> owned && track.kind() == TrackKind.PROPERTY && track.formPath().isEmpty() && track.subject().startsWith("crowd_")
        );
    }

    @Subscribe
    public void onReady(BBSClientReadyEvent event)
    {
        CrowdModels.setup();
        CrowdFilms.setup();
    }
}
