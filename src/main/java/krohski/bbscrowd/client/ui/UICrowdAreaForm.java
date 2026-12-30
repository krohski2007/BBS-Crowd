package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.ui.UIKeys;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.ui.utils.values.UIValues;

import java.util.function.Supplier;

public class UICrowdAreaForm extends UIForm<CrowdAreaForm>
{
    public UICrowdAreaForm()
    {
        super();

        this.defaultPanel = new Panel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("area"), Icons.OUTLINE);
        this.registerDefaultPanels();
    }

    private static class Panel extends UIFormPanel<CrowdAreaForm>
    {
        private final UICirculate type;
        private final UIElement size;
        private final UIElement radius;

        public Panel(UIForm editor)
        {
            super(editor);

            this.type = new UICirculate((b) ->
            {
                this.form.type.set(b.getValue());
                this.updateFields();
            });
            this.type.addLabel(CrowdKeys.lang("area.bounds"));
            this.type.addLabel(CrowdKeys.lang("area.avoid"));
            this.type.addLabel(CrowdKeys.lang("area.gather"));
            this.type.addLabel(CrowdKeys.lang("area.danger"));

            this.size = UI.column(
                UI.label(CrowdKeys.lang("size")),
                UI.row(
                    trackpad(() -> this.form.sizeX).tooltip(UIKeys.GENERAL_X),
                    trackpad(() -> this.form.sizeY).tooltip(UIKeys.GENERAL_Y),
                    trackpad(() -> this.form.sizeZ).tooltip(UIKeys.GENERAL_Z)
                )
            );
            this.radius = UI.labelRow(CrowdKeys.lang("danger_radius"), trackpad(() -> this.form.radius));

            this.options.add(this.type, UICrowdPanel.toggle("enabled", () -> this.form.enabled));
        }

        private static UITrackpad trackpad(Supplier<ValueFloat> value)
        {
            UITrackpad trackpad = UIValues.trackpad(value);

            trackpad.limit(0D, 1000D);

            return trackpad;
        }

        private void updateFields()
        {
            boolean danger = this.form.type.get() == CrowdArea.DANGER;

            this.size.removeFromParent();
            this.radius.removeFromParent();
            this.options.add(danger ? this.radius : this.size);
            this.options.resize();
        }

        @Override
        public void startEdit(CrowdAreaForm form)
        {
            super.startEdit(form);

            this.type.setValue(form.type.get());
            this.updateFields();
        }
    }
}
