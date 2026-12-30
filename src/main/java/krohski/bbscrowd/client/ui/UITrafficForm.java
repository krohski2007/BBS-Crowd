package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.CrowdRoutes;
import krohski.bbscrowd.forms.TrafficForm;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.function.Function;

public class UITrafficForm extends UIForm<TrafficForm>
{
    public UITrafficForm()
    {
        super();

        this.defaultPanel = new Panel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("traffic"), Icons.EXCHANGE);
        this.registerPanel(new UICrowdModelsPanel<TrafficForm>(this, (form) -> form.variants, UICrowdModelsPanel.Kind.TRAFFIC), CrowdKeys.lang("vehicles"), Icons.POSE);
        this.registerDefaultPanels();
    }

    /** Everything on one page: how many, what the road is like, and what drives on it. */
    private static class Panel extends UIFormPanel<TrafficForm>
    {
        private final UICirculate side;
        private final UICirculate ways;
        private final UICirculate ends;
        private final UICirculate fadeStyle;

        public Panel(UIForm editor)
        {
            super(editor);

            this.side = UICrowdPanel.circulate("traffic_side", (v) -> this.form.keepLeft.set(v == 1), "right", "left");
            this.ways = UICrowdPanel.circulate("traffic_ways", (v) -> this.form.oneWay.set(v == 1), "both", "one");
            this.ends = UICrowdPanel.circulate("traffic_ends", (v) -> this.form.loop.set(v == 1), "fade", "loop");
            this.fadeStyle = UICrowdPanel.circulate("fade_style", (v) -> this.form.fadeStyle.set(v), "noise", "smooth", "none");

            UISection road = this.section(CrowdKeys.lang("section.road"), "bbscrowd.road", true);
            UISection mix = this.section(CrowdKeys.lang("section.mix"), "bbscrowd.mix", true);
            UISection looks = this.section(CrowdKeys.lang("section.looks"), "bbscrowd.traffic_looks", false);

            road.fields.add(
                new UIText(CrowdKeys.lang("traffic.hint")),
                new UIButton(CrowdKeys.lang("add.point"), (b) ->
                {
                    CrowdRoutes.addPoint(this.form, 10F);
                    this.editor.editor.refreshFormList();
                }),
                button("add.crossing", () ->
                {
                    CrowdRoutes.addRoute(this.form, 24F, true);
                    this.editor.editor.refreshFormList();
                }),
                this.ways,
                this.side,
                UICrowdPanel.number("lanes", () -> this.form.lanes),
                UICrowdPanel.number("lane_width", () -> this.form.laneWidth),
                this.ends,
                UICrowdPanel.toggle("path_curved", () -> this.form.curved)
            );
            mix.fields.add(
                this.amount("mix_car", (form) -> form.cars),
                this.amount("mix_taxi", (form) -> form.taxis),
                this.amount("mix_van", (form) -> form.vans),
                this.amount("mix_truck", (form) -> form.trucks),
                this.amount("mix_bus", (form) -> form.buses),
                this.amount("mix_bike", (form) -> form.bikes)
            );
            looks.fields.add(
                UICrowdPanel.number("car_gap", () -> this.form.gap),
                UICrowdPanel.number("speed_variation", () -> this.form.speedVariation),
                this.fadeStyle,
                UICrowdPanel.number("fade_time", () -> this.form.fadeTime),
                UICrowdPanel.number("render_distance", () -> this.form.renderDistance),
                UICrowdPanel.toggle("ground", () -> this.form.ground),
                UICrowdPanel.toggle("shadows", () -> this.form.shadows)
            );

            this.options.add(
                UICrowdPanel.number("traffic_count", () -> this.form.count),
                UICrowdPanel.number("traffic_speed", () -> this.form.speed),
                UICrowdPanel.toggle("traffic_stop", () -> this.form.stop),
                UICrowdPanel.toggle("traffic_mingle", () -> this.form.mingle),
                UICrowdPanel.seed(() -> this.form.seed),
                road, mix, looks
            );
        }

        private UIElement amount(String key, Function<TrafficForm, ValueInt> value)
        {
            UIElement row = UICrowdPanel.number(key, () -> value.apply(this.form));

            row.tooltip(CrowdKeys.lang("mix.tooltip"));

            return row;
        }

        private static UIButton button(String key, Runnable action)
        {
            UIButton button = new UIButton(CrowdKeys.lang(key), (b) -> action.run());

            button.tooltip(CrowdKeys.lang(key + ".tooltip"));

            return button;
        }

        @Override
        protected float getDefaultOptionsWidth()
        {
            return 0.28F;
        }

        @Override
        public void startEdit(TrafficForm form)
        {
            super.startEdit(form);

            this.side.setValue(form.keepLeft.get() ? 1 : 0);
            this.ways.setValue(form.oneWay.get() ? 1 : 0);
            this.ends.setValue(form.loop.get() ? 1 : 0);
            this.fadeStyle.setValue(form.fadeStyle.get());
        }
    }
}
