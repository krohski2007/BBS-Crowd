package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.client.CrowdRoutes;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdDoorForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;

/** Where the crowd goes: the routes it follows and the areas it minds. */
public class UICrowdPlacesPanel extends UIFormPanel<CrowdForm>
{
    private final UICirculate ends;
    private final UICirculate direction;
    private final UICirculate surrender;

    public UICrowdPlacesPanel(UIForm editor)
    {
        super(editor);

        this.ends = UICrowdPanel.circulate("path_ends", (v) -> this.form.pathEnds.set(v), "turn", "restart", "loop", "fade");
        this.direction = UICrowdPanel.circulate("direction", (v) -> this.form.direction.set(v), "both", "forward", "backward");
        this.surrender = UICrowdPanel.circulate("surrender", (v) -> this.form.surrender.set(v), "random", "all");

        UISection routes = this.section(CrowdKeys.lang("section.routes"), "bbscrowd.routes", true);
        UISection areas = this.section(CrowdKeys.lang("section.areas"), "bbscrowd.areas", true);

        routes.fields.add(
            new UIButton(CrowdKeys.lang("add.point"), (b) -> this.addPoint()),
            new UIButton(CrowdKeys.lang("add.route"), (b) -> this.addRoute()),
            UICrowdPanel.number("path_width", () -> this.form.pathWidth),
            this.ends,
            this.direction,
            UICrowdPanel.number("switch_chance", () -> this.form.switchChance),
            UICrowdPanel.toggle("path_curved", () -> this.form.pathCurved)
        );
        areas.fields.add(
            this.createAreaButton("focus", CrowdArea.FOCUS, true),
            this.createAreaButton("gather", CrowdArea.GATHER, true),
            this.createAreaButton("avoid_round", CrowdArea.AVOID, true),
            this.createAreaButton("avoid", CrowdArea.AVOID, false),
            this.createAreaButton("bounds", CrowdArea.BOUNDS, false),
            this.createAreaButton("danger", CrowdArea.DANGER, true),
            this.createAreaButton("fear", CrowdArea.FEAR, true),
            this.surrender
        );

        UISection doors = this.section(CrowdKeys.lang("section.doors"), "bbscrowd.doors", true);
        UIButton door = new UIButton(CrowdKeys.lang("add.door"), (b) ->
        {
            CrowdFormSection.addPart(this.form, new CrowdDoorForm(), 2.5F, 0F);
            this.form.version.set(1);
            this.editor.editor.refreshFormList();
        });

        door.tooltip(CrowdKeys.lang("door.hint"));
        doors.fields.add(door, UICrowdPanel.toggle("auto_doors", () -> this.form.autoDoors));

        UISection places = this.section(CrowdKeys.lang("section.places"), "bbscrowd.places", true);

        for (int i = 0; i < CrowdPlaceForm.TYPES.length; i++)
        {
            int type = i;

            places.fields.add(new UIButton(CrowdKeys.lang("add." + CrowdPlaceForm.TYPES[i]), (b) ->
            {
                CrowdPresets.addPlace(this.form, type, 0F, 3F, 0F);
                this.editor.editor.refreshFormList();
            }));
        }

        this.options.add(new UIText(CrowdKeys.lang("places.hint")), routes, places, doors, areas);
    }

    private UIButton createAreaButton(String key, int type, boolean round)
    {
        UIButton button = new UIButton(CrowdKeys.lang("add." + key), (b) ->
        {
            CrowdAreaForm area = CrowdPresets.addArea(this.form, type, round, type == CrowdArea.BOUNDS ? 12F : 4F, 0F, 0F);

            if (type == CrowdArea.FOCUS) area.radius.set(20F);

            this.editor.editor.refreshFormList();
        });

        button.tooltip(CrowdKeys.lang("area." + key + ".tooltip"));

        return button;
    }

    private void addPoint()
    {
        CrowdRoutes.addPoint(this.form, 4F);
        this.editor.editor.refreshFormList();
    }

    private void addRoute()
    {
        CrowdRoutes.addRoute(this.form, 4F, false);
        this.editor.editor.refreshFormList();
    }

    @Override
    protected float getDefaultOptionsWidth()
    {
        return 0.28F;
    }

    @Override
    public void startEdit(CrowdForm form)
    {
        super.startEdit(form);

        this.ends.setValue(form.pathEnds.get());
        this.direction.setValue(form.direction.get());
        this.surrender.setValue(form.surrender.get());
    }
}
