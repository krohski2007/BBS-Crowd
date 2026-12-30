package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdForm;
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

        for (String preset : CrowdPresets.ALL)
        {
            this.category.addForm(CrowdPresets.create(preset));
        }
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
