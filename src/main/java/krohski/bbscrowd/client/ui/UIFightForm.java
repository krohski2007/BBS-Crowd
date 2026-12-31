package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.FightFormRenderer;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.ArrayList;
import java.util.List;

public class UIFightForm extends UIForm<FightForm>
{
    public UIFightForm()
    {
        super();

        this.defaultPanel = new Panel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("fight"), Icons.SKULL);
        this.registerPanel(new UICrowdModelsPanel<FightForm>(this, (form) -> form.variants, UICrowdModelsPanel.Kind.FIGHT), CrowdKeys.lang("models"), Icons.POSE);
        this.registerDefaultPanels();
    }

    /** Everything on one page, with a part for each side. */
    private static class Panel extends UIFormPanel<FightForm>
    {
        private final UICirculate style;
        private final UICirculate outcome;
        private final UICirculate fadeStyle;
        private final List<UICirculate> weapons = new ArrayList<>();
        private final List<UICirculate> colors = new ArrayList<>();
        private final List<UICirculate> outfits = new ArrayList<>();
        private final UIElement covers;
        private final UISection looks;
        private final UICirculate against;

        public Panel(UIForm editor)
        {
            super(editor);

            this.style = UICrowdPanel.circulate("fight_style", (v) ->
            {
                this.form.style.set(v);
                this.updateFields();
            }, "battle", "brawl", "shootout");
            this.outcome = UICrowdPanel.circulate("fight_outcome", (v) -> this.form.outcome.set(v), "endless", "first", "second", "open");
            this.fadeStyle = UICrowdPanel.circulate("fade_style", (v) -> this.form.fadeStyle.set(v), "noise", "smooth", "none");
            this.covers = UICrowdPanel.number("covers", () -> this.form.covers);

            this.options.add(
                this.style,
                this.outcome,
                UICrowdPanel.toggle("fight_start", () -> this.form.fighting),
                new UIText(CrowdKeys.lang("fight.hint")),
                this.createSide(0, "a"),
                this.createSide(1, "b")
            );

            this.against = UICrowdPanel.circulate("fight_against", (v) -> this.form.against.set(v), "none", "a", "b");

            UISection star = this.section(CrowdKeys.lang("section.star"), "bbscrowd.fight_star", true);

            star.fields.add(new UIStarPicker("fight_star", () -> this.form.star, () -> {}), this.against);
            this.options.add(star);

            this.looks = this.section(CrowdKeys.lang("section.looks"), "bbscrowd.fight_looks", false);

            UISection battle = this.section(CrowdKeys.lang("section.fight"), "bbscrowd.fight", true);

            battle.fields.add(
                UICrowdPanel.number("fight_pace", () -> this.form.pace),
                UICrowdPanel.number("fight_width", () -> this.form.width),
                UICrowdPanel.number("body_time", () -> this.form.bodyTime),
                UICrowdPanel.number("warmup", () -> this.form.warmup),
                UICrowdPanel.toggle("fight_mingle", () -> this.form.mingle),
                UICrowdPanel.seed(() -> this.form.seed)
            );
            this.looks.fields.add(
                UICrowdPanel.toggle("weapons", () -> this.form.weapons),
                UICrowdPanel.toggle("fight_effects", () -> this.form.effects),
                UICrowdPanel.number("walk_speed", () -> this.form.walkSpeed),
                UICrowdPanel.number("run_speed", () -> this.form.runSpeed),
                UICrowdPanel.number("size_variation", () -> this.form.sizeVariation),
                this.fadeStyle,
                UICrowdPanel.number("fade_time", () -> this.form.fadeTime),
                UICrowdPanel.number("render_distance", () -> this.form.renderDistance),
                UICrowdPanel.toggle("ground", () -> this.form.ground),
                UICrowdPanel.toggle("shadows", () -> this.form.shadows),
                UICrowdPanel.restore(() -> this.form.takenOut)
            );

            this.options.add(battle, this.looks);
        }

        private UISection createSide(int side, String id)
        {
            UISection section = this.section(CrowdKeys.lang("section.side_" + id), "bbscrowd.side_" + id, true);
            String[] weapons = new String[Weapon.values().length + 1];

            weapons[0] = "mixed";

            for (Weapon weapon : Weapon.values()) weapons[weapon.ordinal() + 1] = weapon.id;

            UICirculate color = UICrowdPanel.circulate("side_color", (v) ->
            {
                this.form.sides[side].color.set(v);
                this.updateColors();
            }, FightForm.COLORS);

            this.weapons.add(UICrowdPanel.circulate("weapon", (v) -> this.form.sides[side].weapon.set(v), weapons));
            this.colors.add(color);
            this.outfits.add(UICrowdPanel.circulate("outfit", (v) -> this.form.sides[side].outfit.set(v), "auto", "knight", "gunman", "people"));

            section.fields.add(
                UICrowdPanel.number("fight_count", () -> this.form.sides[side].count),
                this.weapons.get(side),
                this.outfits.get(side),
                color,
                UICrowdPanel.toggle("fight_retreat", () -> this.form.sides[side].retreat)
            );

            return section;
        }

        /** The buttons are as colourful as the sides. */
        private void updateColors()
        {
            for (int i = 0; i < 2; i++)
            {
                this.colors.get(i).color(FightFormRenderer.getColor(this.form.sides[i].color.get()));
            }
        }

        private void updateFields()
        {
            this.covers.removeFromParent();

            if (this.form.style.get() == FightInput.SHOOTOUT) this.options.addAfter(this.outcome, this.covers);

            this.options.resize();
        }

        @Override
        protected float getDefaultOptionsWidth()
        {
            return 0.28F;
        }

        @Override
        public void startEdit(FightForm form)
        {
            super.startEdit(form);

            this.style.setValue(form.style.get());
            this.outcome.setValue(form.outcome.get());
            this.against.setValue(form.against.get());
            this.fadeStyle.setValue(form.fadeStyle.get());

            for (int i = 0; i < 2; i++)
            {
                this.weapons.get(i).setValue(form.sides[i].weapon.get());
                this.colors.get(i).setValue(form.sides[i].color.get());
                this.outfits.get(i).setValue(form.sides[i].outfit.get());
            }

            this.updateColors();
            this.updateFields();
        }
    }
}
