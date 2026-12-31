package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdDoorForm;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UICrowdDoorForm extends UIForm<CrowdDoorForm>
{
    public UICrowdDoorForm()
    {
        super();

        UIFormPanel<CrowdDoorForm> panel = new Panel(this);

        this.registerPanel(panel, CrowdKeys.lang("door"), Icons.IN);
        this.registerDefaultPanels();

        /* Moving it is what it gets picked for */
        this.defaultPanel = this.generalPanel == null ? panel : (UIFormPanel) this.generalPanel;
    }

    private static class Panel extends UIFormPanel<CrowdDoorForm>
    {
        public Panel(UIForm editor)
        {
            super(editor);

            this.options.add(UICrowdPanel.toggle("door_opens", () -> this.form.opens), new UIText(CrowdKeys.lang("door.hint")));
        }
    }
}
