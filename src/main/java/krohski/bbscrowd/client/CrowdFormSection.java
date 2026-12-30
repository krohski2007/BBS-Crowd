package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPointForm;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import mchorse.bbs_mod.forms.FormCategories;
import mchorse.bbs_mod.forms.categories.FormCategory;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.sections.FormSection;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.Collections;
import java.util.List;

/** The crowds in the list of forms, ready to be placed. */
public class CrowdFormSection extends FormSection
{
    private FormCategory category;

    public CrowdFormSection(FormCategories parent)
    {
        super(parent);
    }

    @Override
    public void initiate()
    {
        this.category = new FormCategory(CrowdKeys.lang("title"), this.parent.preferences.visible("bbscrowd")).icon(Icons.USER);

        this.category.addForm(createStreet());
        this.category.addForm(createSquare());
        this.category.addForm(createAudience());
    }

    private static CrowdForm createStreet()
    {
        CrowdForm form = new CrowdForm();

        form.name.set(CrowdKeys.lang("preset.street").get());
        addPart(form, new CrowdPointForm(), 0F, -10F);
        addPart(form, new CrowdPointForm(), 0F, 0F);
        addPart(form, new CrowdPointForm(), 0F, 10F);

        return form;
    }

    private static CrowdForm createSquare()
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm area = new CrowdAreaForm();

        form.name.set(CrowdKeys.lang("preset.square").get());
        form.behavior.set(CrowdInput.WANDER);
        area.sizeX.set(16F);
        area.sizeZ.set(16F);
        addPart(form, area, 0F, 0F);

        return form;
    }

    private static CrowdForm createAudience()
    {
        CrowdForm form = new CrowdForm();
        CrowdAreaForm area = new CrowdAreaForm();

        form.name.set(CrowdKeys.lang("preset.audience").get());
        form.behavior.set(CrowdInput.STAND);
        form.gather.set(true);
        area.type.set(CrowdArea.GATHER);
        addPart(form, area, 0F, 0F);

        return form;
    }

    /** Hang something onto the crowd, at given place around it. */
    public static BodyPart addPart(CrowdForm form, Form child, float x, float z)
    {
        BodyPart part = new BodyPart("");

        part.setForm(child);
        part.transform.get().translate.set(x, 0F, z);
        form.parts.addBodyPart(part);

        return part;
    }

    @Override
    public List<FormCategory> getCategories()
    {
        return Collections.singletonList(this.category);
    }
}
