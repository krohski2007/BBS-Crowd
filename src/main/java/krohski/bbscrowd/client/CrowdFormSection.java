package krohski.bbscrowd.client;

import mchorse.bbs_mod.forms.FormCategories;
import mchorse.bbs_mod.forms.categories.FormCategory;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.sections.FormSection;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The crowds, the traffic and the fights in the list of forms, ready to be placed. */
public class CrowdFormSection extends FormSection
{
    private final List<FormCategory> categories = new ArrayList<>();

    public CrowdFormSection(FormCategories parent)
    {
        super(parent);
    }

    @Override
    public void initiate()
    {
        this.categories.clear();
        this.add("title", "bbscrowd", Icons.USER, CrowdPresets.ALL);
        this.add("tales", "bbscrowd_tales", Icons.FAVORITE, CrowdPresets.TALES);
        this.add("traffic", "bbscrowd_traffic", Icons.EXCHANGE, CrowdPresets.TRAFFIC);
        this.add("fight", "bbscrowd_fight", Icons.SKULL, CrowdPresets.FIGHTS);
        this.add("chase", "bbscrowd_chase", Icons.FORWARD, CrowdPresets.CHASES);
    }

    private void add(String title, String id, Icon icon, List<String> presets)
    {
        FormCategory category = new FormCategory(CrowdKeys.lang(title), this.parent.preferences.visible(id)).icon(icon);

        for (String preset : presets)
        {
            category.addForm(CrowdPresets.createAny(preset));
        }

        this.categories.add(category);
    }

    /** Hang something onto a crowd, the traffic or a fight, at given place around it. */
    public static BodyPart addPart(Form form, Form child, float x, float z)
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
        return Collections.unmodifiableList(this.categories);
    }
}
