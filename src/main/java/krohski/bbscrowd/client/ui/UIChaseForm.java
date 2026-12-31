package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.CrowdRoutes;
import krohski.bbscrowd.forms.ChaseForm;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.List;

public class UIChaseForm extends UIForm<ChaseForm>
{
    public UIChaseForm()
    {
        super();

        this.defaultPanel = new Panel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("chase"), Icons.FORWARD);
        this.registerPanel(new UICrowdModelsPanel<ChaseForm>(this, (form) -> form.variants, UICrowdModelsPanel.Kind.CHASE), CrowdKeys.lang("models"), Icons.POSE);
        this.registerDefaultPanels();
    }

    /** Who runs, who follows, and which way. */
    private static class Panel extends UIFormPanel<ChaseForm>
    {
        private final UICirculate drives;
        private final UICirculate ending;
        private final UICirculate ends;
        private final UICirculate fadeStyle;
        private final UIElement runners;
        private final UIElement speed;
        private final UISection route;
        private final UISection police;
        private final UISection looks;

        public Panel(UIForm editor)
        {
            super(editor);

            this.drives = UICrowdPanel.circulate("chase_drives", (v) ->
            {
                this.form.drives.set(v == 1);
                this.updateFields();
            }, "foot", "car");
            this.ending = UICrowdPanel.circulate("chase_ending", (v) -> this.form.ending.set(v), "escape", "caught");
            this.ends = UICrowdPanel.circulate("chase_loop", (v) ->
            {
                this.form.loop.set(v == 1);
                this.updateFields();
            }, "open", "loop");
            this.fadeStyle = UICrowdPanel.circulate("fade_style", (v) -> this.form.fadeStyle.set(v), "noise", "smooth", "none");
            this.runners = UICrowdPanel.number("chase_runners", () -> this.form.runners);
            this.speed = UICrowdPanel.number("chase_speed", () -> this.form.speed);
            this.route = this.section(CrowdKeys.lang("section.chase_route"), "bbscrowd.chase_route", true);
            this.police = this.section(CrowdKeys.lang("section.police"), "bbscrowd.police", true);
            this.looks = this.section(CrowdKeys.lang("section.looks"), "bbscrowd.chase_looks", false);

            this.options.add(
                mchorse.bbs_mod.ui.utils.UI.label(CrowdKeys.lang("chase_star")),
                new UIStarPicker("chase_star", () -> this.form.star, this::updateFields),
                UICrowdPanel.toggle("chase_start", () -> this.form.running),
                UICrowdPanel.toggle("chase_caught", () -> this.form.caught)
            );
            this.route.fields.add(
                new UIText(CrowdKeys.lang("chase.hint")),
                new UIButton(CrowdKeys.lang("add.point"), (b) ->
                {
                    CrowdRoutes.addPoint(this.form, 8F);
                    this.editor.editor.refreshFormList();
                }),
                this.ends,
                UICrowdPanel.toggle("path_curved", () -> this.form.curved)
            );
            this.police.fields.add(
                UICrowdPanel.number("chase_cops", () -> this.form.cops),
                UICrowdPanel.number("chase_cars", () -> this.form.cars),
                UICrowdPanel.number("chase_gap", () -> this.form.gap),
                UICrowdPanel.number("chase_scatter", () -> this.form.scatter),
                UICrowdPanel.toggle("chase_guns", () -> this.form.guns)
            );
            this.looks.fields.add(
                UICrowdPanel.toggle("chase_mingle", () -> this.form.mingle),
                UICrowdPanel.seed(() -> this.form.seed),
                UICrowdPanel.toggle("auto_sky", () -> this.form.autoSky),
                this.fadeStyle,
                UICrowdPanel.number("fade_time", () -> this.form.fadeTime),
                UICrowdPanel.number("render_distance", () -> this.form.renderDistance),
                UICrowdPanel.toggle("ground", () -> this.form.ground),
                UICrowdPanel.toggle("shadows", () -> this.form.shadows),
                UICrowdPanel.restore(() -> this.form.takenOut)
            );
        }

        /** With a replay to run after there is no need for a route, nor for someone who runs. */
        private void updateFields()
        {
            boolean replay = !this.form.star.get().isEmpty();

            for (UIElement element : List.of(this.drives, this.runners, this.speed, this.ending, this.route, this.police, this.looks)) element.removeFromParent();

            if (!replay)
            {
                this.options.add(this.drives);

                if (!this.form.drives.get()) this.options.add(this.runners);

                this.options.add(this.speed);

                if (!this.form.loop.get()) this.options.add(this.ending);
            }

            this.options.add(this.police);

            if (!replay) this.options.add(this.route);

            this.options.add(this.looks);
            this.options.resize();
        }

        @Override
        protected float getDefaultOptionsWidth()
        {
            return 0.28F;
        }

        @Override
        public void startEdit(ChaseForm form)
        {
            super.startEdit(form);

            this.drives.setValue(form.drives.get() ? 1 : 0);
            this.ending.setValue(form.ending.get());
            this.ends.setValue(form.loop.get() ? 1 : 0);
            this.fadeStyle.setValue(form.fadeStyle.get());
            this.updateFields();
        }
    }
}
