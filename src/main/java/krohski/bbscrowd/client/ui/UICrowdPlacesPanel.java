package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdFormSection;
import krohski.bbscrowd.client.CrowdKeys;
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

    public UICrowdPlacesPanel(UIForm editor)
    {
        super(editor);

        this.ends = new UICirculate((b) -> this.form.pathEnds.set(b.getValue()));
        this.ends.addLabel(CrowdKeys.lang("path_ends.turn"));
        this.ends.addLabel(CrowdKeys.lang("path_ends.restart"));
        this.ends.addLabel(CrowdKeys.lang("path_ends.loop"));
        this.ends.tooltip(CrowdKeys.lang("path_ends.tooltip"));

        UISection routes = this.section(CrowdKeys.lang("section.routes"), "bbscrowd.routes", true);
        UISection areas = this.section(CrowdKeys.lang("section.areas"), "bbscrowd.areas", true);

        routes.fields.add(
            new UIButton(CrowdKeys.lang("add.point"), (b) -> this.addPoint()),
            new UIButton(CrowdKeys.lang("add.route"), (b) -> this.addRoute()),
            UICrowdPanel.number("path_width", () -> this.form.pathWidth),
            this.ends,
            UICrowdPanel.toggle("two_way", () -> this.form.twoWay),
            UICrowdPanel.toggle("path_curved", () -> this.form.pathCurved)
        );
        areas.fields.add(
            this.createAreaButton("bounds", CrowdArea.BOUNDS),
            this.createAreaButton("avoid", CrowdArea.AVOID),
            this.createAreaButton("gather", CrowdArea.GATHER),
            this.createAreaButton("danger", CrowdArea.DANGER)
        );

        this.options.add(new UIText(CrowdKeys.lang("places.hint")), routes, areas);
    }

    private UIButton createAreaButton(String key, int type)
    {
        UIButton button = new UIButton(CrowdKeys.lang("add." + key), (b) ->
        {
            CrowdAreaForm area = new CrowdAreaForm();

            area.type.set(type);

            if (type != CrowdArea.BOUNDS)
            {
                area.sizeX.set(4F);
                area.sizeZ.set(4F);
            }

            CrowdFormSection.addPart(this.form, area, 0F, 0F);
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
    }
}
