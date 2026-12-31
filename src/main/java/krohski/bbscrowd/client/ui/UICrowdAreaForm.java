package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.ui.UIKeys;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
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
        private final UIElement diameter;
        private final UIToggle round;
        private final UIElement follow;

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
            this.type.addLabel(CrowdKeys.lang("area.focus"));
            this.type.addLabel(CrowdKeys.lang("area.fear"));
            this.follow = UI.column(
                UI.label(CrowdKeys.lang("area_follow")),
                new UIStarPicker("area_follow", () -> this.form.follow, this::center).single()
            );

            this.size = UI.column(
                UI.label(CrowdKeys.lang("size")),
                UI.row(
                    trackpad(() -> this.form.sizeX).tooltip(UIKeys.GENERAL_X),
                    trackpad(() -> this.form.sizeY).tooltip(UIKeys.GENERAL_Y),
                    trackpad(() -> this.form.sizeZ).tooltip(UIKeys.GENERAL_Z)
                )
            );
            this.round = new UIToggle(CrowdKeys.lang("round"), (b) ->
            {
                this.form.round.set(b.getValue());
                this.updateFields();
            });
            this.round.tooltip(CrowdKeys.lang("round.tooltip"));
            this.diameter = UI.labelRow(CrowdKeys.lang("diameter"), trackpad(() -> this.form.sizeX));
            this.radius = UI.labelRow(CrowdKeys.lang("danger_radius"), trackpad(() -> this.form.radius));

            this.options.add(this.type, UICrowdPanel.toggle("enabled", () -> this.form.enabled));
        }

        private static UITrackpad trackpad(Supplier<ValueFloat> value)
        {
            UITrackpad trackpad = UIValues.trackpad(value);

            trackpad.limit(0D, 1000D);

            return trackpad;
        }

        /** Right on top of whoever it follows from now on, instead of as far away as it happens to be. */
        private void center()
        {
            if (this.form.follow.get().isEmpty() || this.form.getParentForm() == null) return;

            for (BodyPart part : this.form.getParentForm().parts.getAllTyped())
            {
                if (part.getForm() == this.form) part.transform.get().translate.set(0F, 0F, 0F);
            }
        }

        private void updateFields()
        {
            int type = this.form.type.get();
            boolean range = type == CrowdArea.DANGER || type == CrowdArea.FOCUS;

            for (UIElement element : new UIElement[] {this.round, this.size, this.diameter, this.radius, this.follow}) element.removeFromParent();

            if (range) this.options.add(this.radius);
            else this.options.add(this.round, this.form.round.get() ? this.diameter : this.size);

            this.options.add(this.follow);
            this.options.resize();
        }

        @Override
        public void startEdit(CrowdAreaForm form)
        {
            super.startEdit(form);

            this.type.setValue(form.type.get());
            this.round.setValue(form.round.get());
            this.updateFields();
        }
    }
}
