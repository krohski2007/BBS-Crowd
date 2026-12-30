package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdPointForm;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.ui.utils.values.UIValues;

public class UICrowdPointForm extends UIForm<CrowdPointForm>
{
    public UICrowdPointForm()
    {
        super();

        UIFormPanel<CrowdPointForm> panel = new Panel(this);

        this.registerPanel(panel, CrowdKeys.lang("point"), Icons.CURVES);
        this.registerDefaultPanels();

        /* Moving it is what it gets picked for */
        this.defaultPanel = this.generalPanel == null ? panel : (UIFormPanel) this.generalPanel;
    }

    private static class Panel extends UIFormPanel<CrowdPointForm>
    {
        public Panel(UIForm editor)
        {
            super(editor);

            UITrackpad route = new UITrackpad((v) -> this.form.route.set(v.intValue() - 1));

            route.limit(1, 64, true);
            route.tooltip(CrowdKeys.lang("route.tooltip"));
            UIValues.resettable(route, () -> this.form.route, () -> route.setValue(this.form.route.get() + 1));
            this.route = route;

            UITrackpad stop = UIValues.trackpad(() -> this.form.stop);

            stop.limit(0D, 1D);
            stop.tooltip(CrowdKeys.lang("stop.tooltip"));

            this.options.add(UI.labelRow(CrowdKeys.lang("route"), route), UI.labelRow(CrowdKeys.lang("stop"), stop), new UIText(CrowdKeys.lang("point.hint")));
        }

        private final UITrackpad route;

        @Override
        public void startEdit(CrowdPointForm form)
        {
            super.startEdit(form);

            this.route.setValue(form.route.get() + 1);
        }
    }
}
