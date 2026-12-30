package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdForm;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UICrowdForm extends UIForm<CrowdForm>
{
    public UICrowdForm()
    {
        super();

        this.defaultPanel = new UICrowdPanel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("title"), Icons.USER);
        this.registerPanel(new UICrowdModelsPanel<CrowdForm>(this, (form) -> form.variants, UICrowdModelsPanel.Kind.CROWD), CrowdKeys.lang("models"), Icons.POSE);
        this.registerPanel(new UICrowdPlacesPanel(this), CrowdKeys.lang("places"), Icons.CURVES);
        this.registerDefaultPanels();
    }
}
