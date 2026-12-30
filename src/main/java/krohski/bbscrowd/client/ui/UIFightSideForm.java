package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.FightSideForm;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UIFightSideForm extends UIForm<FightSideForm>
{
    public UIFightSideForm()
    {
        super();

        Panel panel = new Panel(this);

        this.registerPanel(panel, CrowdKeys.lang("fight_side"), Icons.SHARD);
        this.registerDefaultPanels();

        /* Moving it is what it gets picked for */
        this.defaultPanel = this.generalPanel == null ? panel : (UIFormPanel) this.generalPanel;
    }

    private static class Panel extends UIFormPanel<FightSideForm>
    {
        private final UICirculate side;

        public Panel(UIForm editor)
        {
            super(editor);

            this.side = UICrowdPanel.circulate("fight_side", (v) -> this.form.side.set(v), "a", "b");
            this.options.add(this.side, new UIText(CrowdKeys.lang("fight_side.hint")));
        }

        @Override
        public void startEdit(FightSideForm form)
        {
            super.startEdit(form);

            this.side.setValue(form.side.get());
        }
    }
}
