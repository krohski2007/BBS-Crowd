package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.TrafficSpotForm;
import krohski.bbscrowd.sim.TrafficInput;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UITrafficSpotForm extends UIForm<TrafficSpotForm>
{
    public UITrafficSpotForm()
    {
        super();

        this.defaultPanel = new Panel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("spot"), Icons.LIST);
        this.registerDefaultPanels();
    }

    private static class Panel extends UIFormPanel<TrafficSpotForm>
    {
        private static final String[] TYPES = {"crosswalk", "stop", "crash"};

        private final UICirculate type;
        private final UIElement light;
        private final UIElement cars;
        private final UIElement people;
        private final UIElement time;
        private UIText hint;

        public Panel(UIForm editor)
        {
            super(editor);

            this.type = UICrowdPanel.circulate("spot", (v) ->
            {
                this.form.type.set(v);
                this.updateFields();
            }, TYPES);
            this.light = UICrowdPanel.toggle("spot_light", () -> this.form.light);
            this.cars = UICrowdPanel.toggle("spot_cars", () -> this.form.cars);
            this.people = UICrowdPanel.number("spot_people", () -> this.form.people);
            this.time = UICrowdPanel.number("spot_time", () -> this.form.time);
            this.options.add(this.type, UICrowdPanel.toggle("enabled", () -> this.form.enabled));
        }

        private void updateFields()
        {
            int type = this.form.type.get();

            for (UIElement element : new UIElement[] {this.light, this.cars, this.people, this.time}) element.removeFromParent();

            if (this.hint != null) this.hint.removeFromParent();

            if (type == TrafficInput.CROSSWALK) this.options.add(this.light);
            if (type == TrafficInput.STOP) this.options.add(this.people, this.time, this.cars);

            this.hint = new UIText(CrowdKeys.lang("spot." + TYPES[type] + ".hint"));
            this.options.add(this.hint);
            this.options.resize();
        }

        @Override
        public void startEdit(TrafficSpotForm form)
        {
            super.startEdit(form);

            this.type.setValue(form.type.get());
            this.updateFields();
        }
    }
}
