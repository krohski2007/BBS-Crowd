package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.CrowdPresets;
import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import org.joml.Vector3f;

/** Where the crowd goes: the routes it follows and the areas it minds. */
public class UICrowdPlacesPanel extends UIFormPanel<CrowdForm>
{
    private final UICirculate ends;
    private final UICirculate direction;

    public UICrowdPlacesPanel(UIForm editor)
    {
        super(editor);

        this.ends = UICrowdPanel.circulate("path_ends", (v) -> this.form.pathEnds.set(v), "turn", "restart", "loop", "fade");
        this.direction = UICrowdPanel.circulate("direction", (v) -> this.form.direction.set(v), "both", "forward", "backward");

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
            this.createAreaButton("danger", CrowdArea.DANGER, true)
        );

        this.options.add(new UIText(CrowdKeys.lang("places.hint")), routes, areas);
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

    /** One more point after the last one, in the direction the route was going. */
    private void addPoint()
    {
        Vector3f last = null;
        Vector3f previous = null;
        int route = 0;

        for (BodyPart part : this.form.parts.getAllTyped())
        {
            if (part.getForm() instanceof CrowdPointForm point)
            {
                previous = route == point.route.get() ? last : null;
                route = point.route.get();
                last = new Vector3f(part.transform.get().translate).add(point.transform.get().translate);
            }
        }

        float x = 0F;
        float z = 0F;

        if (last != null)
        {
            Vector3f step = previous == null ? new Vector3f(0F, 0F, 4F) : new Vector3f(last).sub(previous);

            step.y = 0F;

            if (step.length() < 0.5F) step.set(0F, 0F, 4F);

            step.normalize(4F);
            x = last.x + step.x;
            z = last.z + step.z;
        }

        this.addPoint(route, x, z);
        this.editor.editor.refreshFormList();
    }

    private void addRoute()
    {
        int route = 0;

        for (BodyPart part : this.form.parts.getAllTyped())
        {
            if (part.getForm() instanceof CrowdPointForm point)
            {
                route = Math.max(route, point.route.get() + 1);
            }
        }

        this.addPoint(route, route * 4F, -4F);
        this.addPoint(route, route * 4F, 4F);
        this.editor.editor.refreshFormList();
    }

    private void addPoint(int route, float x, float z)
    {
        CrowdPointForm point = new CrowdPointForm();

        point.route.set(route);
        CrowdFormSection.addPart(this.form, point, x, z);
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
    }
}
