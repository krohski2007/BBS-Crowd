package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.StageForm;
import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.ui.UIKeys;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.controller.ReplayContextAction;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.colors.Colors;

import java.util.List;
import java.util.function.Supplier;

/** Picks who it's all about: one of the replays of the film, everyone who is played, or nobody. */
public class UIStarPicker extends UIButton
{
    private final Supplier<ValueString> value;
    private final Runnable changed;
    private String shown;

    private boolean single;

    /** One of them, and not everyone. */
    public UIStarPicker single()
    {
        this.single = true;

        return this;
    }

    public UIStarPicker(String key, Supplier<ValueString> value, Runnable changed)
    {
        super(CrowdKeys.lang("star.none"), null);

        this.value = value;
        this.changed = changed;
        this.callback = (b) -> this.open();
        this.tooltip(CrowdKeys.lang(key + ".tooltip"));
    }

    private static UIFilmPanel getPanel(UIContext context)
    {
        List<UIFilmPanel> panels = context.menu.main.getChildren(UIFilmPanel.class);

        return panels.isEmpty() ? null : panels.get(0);
    }

    private static List<Replay> getReplays(UIContext context)
    {
        UIFilmPanel panel = getPanel(context);

        return panel == null || panel.getData() == null ? List.of() : panel.getData().replays.getList();
    }

    private void open()
    {
        UIContext context = this.getContext();
        String current = this.value.get().get();

        context.replaceContextMenu((menu) ->
        {
            menu.autoKeys();
            menu.action(Icons.CLOSE, UIKeys.GENERAL_NONE, Colors.NEGATIVE, () -> this.pick(""));
            if (!this.single) menu.action(Icons.USER, CrowdKeys.lang("star.everyone"), () -> this.pick(StageForm.EVERYONE));

            for (Replay replay : getReplays(context))
            {
                /* Only what can be played, and not another crowd */
                if (replay.form.get() == null || replay.form.get() instanceof StageForm) continue;

                String id = replay.getId();

                menu.action(new ReplayContextAction(replay, IKey.raw(replay.getName()), () -> this.pick(id), id.equals(current) ? BBSSettings.primaryColor(0) : 0));
            }
        });
    }

    private void pick(String id)
    {
        this.value.get().set(id);
        this.changed.run();
    }

    @Override
    public void render(UIContext context)
    {
        String id = this.value.get() == null ? "" : this.value.get().get();

        if (!id.equals(this.shown))
        {
            this.shown = id;

            IKey name = CrowdKeys.lang("star.none");

            if (id.equals(StageForm.EVERYONE)) name = CrowdKeys.lang("star.everyone");
            else if (!id.isEmpty())
            {
                name = CrowdKeys.lang("star.gone");

                for (Replay replay : getReplays(context)) if (replay.getId().equals(id)) name = IKey.raw(replay.getName());
            }

            this.label = name;
        }

        super.render(context);
    }
}
