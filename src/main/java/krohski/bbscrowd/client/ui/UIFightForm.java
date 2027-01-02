package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.client.CrowdRoutes;
import krohski.bbscrowd.client.FightFormRenderer;
import krohski.bbscrowd.forms.CrowdDoorForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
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
        private final List<UICirculate> magic = new ArrayList<>();
        private final List<UICirculate> monsters = new ArrayList<>();
        /** Riders, wizards and monsters, which only battles have */
        private final List<UIElement> extras = new ArrayList<>();
        private final List<UISection> sections = new ArrayList<>();
        private final UIElement things;
        private final UIElement covers;
        private final UISection looks;
        private final UICirculate against;
        private final UICirculate surrender;
        private final UIElement spread;
        private final UISection police;
        private final UISection fear;
        private final UIElement upgrade;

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
                UICrowdPanel.number("fight_ruins", () -> this.form.ruins),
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

            this.surrender = UICrowdPanel.circulate("surrender", (v) -> this.form.surrender.set(v), "random", "all");
            this.spread = UICrowdPanel.toggle("fight_spread", () -> this.form.spread);
            this.things = UICrowdPanel.toggle("fight_things", () -> this.form.things);
            this.police = this.section(CrowdKeys.lang("section.raid"), "bbscrowd.raid", true);
            this.fear = this.section(CrowdKeys.lang("section.fear"), "bbscrowd.fight_fear", true);
            this.upgrade = new UIButton(CrowdKeys.lang("upgrade"), (b) ->
            {
                this.form.version.set(1);
                this.form.spread.set(true);
                this.updateFields();
            });
            this.upgrade.tooltip(CrowdKeys.lang("upgrade.tooltip"));

            UIButton road = new UIButton(CrowdKeys.lang("add.raid_road"), (b) ->
            {
                if (this.count(CrowdPointForm.class) == 0) CrowdRoutes.addPoint(this.form, 0, 0F, -26F);
                else CrowdRoutes.addPoint(this.form, -8F);

                this.editor.editor.refreshFormList();
            });
            UIButton door = new UIButton(CrowdKeys.lang("add.door"), (b) ->
            {
                CrowdFormSection.addPart(this.form, new CrowdDoorForm(), 5F, 0F);
                this.editor.editor.refreshFormList();
            });
            UIButton area = new UIButton(CrowdKeys.lang("add.fear"), (b) ->
            {
                CrowdPresets.addArea(this.form, CrowdArea.FEAR, true, 6F, 0F, 0F);
                this.editor.editor.refreshFormList();
            });

            road.tooltip(CrowdKeys.lang("add.raid_road.tooltip"));
            door.tooltip(CrowdKeys.lang("add.raid_door.tooltip"));
            area.tooltip(CrowdKeys.lang("area.fear.tooltip"));
            this.police.fields.add(UICrowdPanel.number("fight_police", () -> this.form.police), road, door);
            this.fear.fields.add(this.surrender, area);

            this.options.add(battle, this.fear, this.looks);
        }

        private UISection createSide(int side, String id)
        {
            UISection section = this.section(CrowdKeys.lang("section.side_" + id), "bbscrowd.side_" + id, true);
            /* All of them but the last one, which is for those who are big enough */
            String[] weapons = new String[Weapon.values().length];

            weapons[0] = "mixed";

            for (Weapon weapon : Weapon.values()) if (weapon != Weapon.CLUB) weapons[weapon.ordinal() + 1] = weapon.id;

            UICirculate color = UICrowdPanel.circulate("side_color", (v) ->
            {
                this.form.sides[side].color.set(v);
                this.updateColors();
            }, FightForm.COLORS);

            this.weapons.add(UICrowdPanel.circulate("weapon", (v) -> this.form.sides[side].weapon.set(v), weapons));
            this.colors.add(color);
            this.outfits.add(UICrowdPanel.circulate("outfit", (v) -> this.form.sides[side].outfit.set(v), FightForm.OUTFITS));
            this.magic.add(UICrowdPanel.circulate("magic", (v) -> this.form.sides[side].magic.set(v), FightForm.MAGIC));
            this.monsters.add(UICrowdPanel.circulate("monster", (v) -> this.form.sides[side].monster.set(v), "ogre", "ogre_grey", "ogre_red", "golem", "golem_sand", "golem_dark"));

            section.fields.add(
                UICrowdPanel.number("fight_count", () -> this.form.sides[side].count),
                this.weapons.get(side),
                this.outfits.get(side),
                color,
                UICrowdPanel.toggle("fight_retreat", () -> this.form.sides[side].retreat)
            );

            /* Closed at first, as most battles do without */
            UISection extras = this.section(CrowdKeys.lang("section.extras"), "bbscrowd.extras_" + id, false);

            extras.fields.add(
                UICrowdPanel.number("riders", () -> this.form.sides[side].riders),
                UICrowdPanel.number("mages", () -> this.form.sides[side].mages),
                this.magic.get(side),
                UICrowdPanel.number("bosses", () -> this.form.sides[side].bosses),
                this.monsters.get(side)
            );

            this.extras.add(extras);
            this.sections.add(section);

            return section;
        }

        private int count(Class<?> type)
        {
            int count = 0;

            for (BodyPart part : this.form.parts.getAllTyped()) if (type.isInstance(part.getForm())) count += 1;

            return count;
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

            boolean brawl = this.form.style.get() == FightInput.BRAWL;

            for (int i = 0; i < 2; i++)
            {
                this.extras.get(i).removeFromParent();

                if (this.form.style.get() == FightInput.BATTLE) this.sections.get(i).fields.add(this.extras.get(i));
            }

            this.things.removeFromParent();
            this.spread.removeFromParent();
            this.police.removeFromParent();
            this.upgrade.removeFromParent();

            if (brawl && this.form.version.get() == 0) this.options.addAfter(this.outcome, this.upgrade);
            else if (brawl)
            {
                this.options.addAfter(this.outcome, this.things);
                this.options.addAfter(this.outcome, this.spread);
                this.options.addBefore(this.fear, this.police);
            }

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
            this.surrender.setValue(form.surrender.get());
            this.fadeStyle.setValue(form.fadeStyle.get());

            for (int i = 0; i < 2; i++)
            {
                this.weapons.get(i).setValue(form.sides[i].weapon.get());
                this.colors.get(i).setValue(form.sides[i].color.get());
                this.outfits.get(i).setValue(form.sides[i].outfit.get());
                this.magic.get(i).setValue(form.sides[i].magic.get());
                this.monsters.get(i).setValue(form.sides[i].monster.get());
            }

            this.updateColors();
            this.updateFields();
        }
    }
}
