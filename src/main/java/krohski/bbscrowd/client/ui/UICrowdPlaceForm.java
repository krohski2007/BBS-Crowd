package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.sim.Place;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UICrowdPlaceForm extends UIForm<CrowdPlaceForm>
{
    public UICrowdPlaceForm()
    {
        super();

        this.defaultPanel = new Panel(this);

        this.registerPanel(this.defaultPanel, CrowdKeys.lang("place"), Icons.BLOCK);
        this.registerDefaultPanels();
    }

    private static class Panel extends UIFormPanel<CrowdPlaceForm>
    {
        private final UICirculate type;
        private final UICirculate goods;
        private final UIElement waiters;

        public Panel(UIForm editor)
        {
            super(editor);

            this.type = UICrowdPanel.circulate("place", (v) ->
            {
                this.form.type.set(v);
                this.updateFields();
            }, CrowdPlaceForm.TYPES);
            this.goods = UICrowdPanel.circulate("goods", (v) -> this.form.goods.set(v), CrowdPlaceForm.GOODS);

            this.waiters = UICrowdPanel.number("waiters", () -> this.form.waiters);

            this.options.add(this.type, UICrowdPanel.number("people", () -> this.form.people), new UIText(CrowdKeys.lang("place.hint")));
        }

        private void updateFields()
        {
            this.goods.removeFromParent();
            this.waiters.removeFromParent();

            if (this.form.type.get() == Place.STALL) this.options.addAfter(this.type, this.goods);

            if (this.form.type.get() == Place.BAR) this.options.addAfter(this.type, this.waiters);

            this.options.resize();
        }

        @Override
        public void startEdit(CrowdPlaceForm form)
        {
            super.startEdit(form);

            this.type.setValue(form.type.get());
            this.goods.setValue(form.goods.get());
            this.updateFields();
        }
    }
}
