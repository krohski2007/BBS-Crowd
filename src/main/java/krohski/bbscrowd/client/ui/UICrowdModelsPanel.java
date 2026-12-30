package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdAnimations;
import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdMode;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.animation.ActionConfig;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.UINestedEdit;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.input.list.UIStringList;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.ui.utils.pose.UIActionsConfigEditor;
import mchorse.bbs_mod.ui.utils.values.UIValues;

import java.util.ArrayList;
import java.util.List;

/** Who the crowd is made of, and which of their animations is which. */
public class UICrowdModelsPanel extends UIFormPanel<CrowdForm>
{
    private UIStringList list;
    private final UIIcon remove;
    private final UIElement fields;
    private final UINestedEdit pick;
    private final UIElement numbers;
    private final UIActionsConfigEditor actions;
    private final UIElement copy;
    private final UIText hint;

    private CrowdVariant variant;

    public UICrowdModelsPanel(UIForm editor)
    {
        super(editor);

        UIIcon add = new UIIcon(Icons.ADD, (b) -> this.addVariant());

        add.tooltip(CrowdKeys.lang("models.add"));
        this.remove = new UIIcon(Icons.REMOVE, (b) -> this.removeVariant());
        this.remove.tooltip(CrowdKeys.lang("models.remove"));

        this.list = new UIStringList((l) -> this.setVariant(this.list.getIndex()));
        this.list.background().h(80);

        this.pick = new UINestedEdit(this::openForms);
        this.numbers = UI.column(
            UI.labelRow(CrowdKeys.lang("weight"), UICrowdPanel.VALUE_WIDTH, UIValues.trackpad(() -> this.variant.weight).limit(0D, 100D, true)),
            UI.labelRow(CrowdKeys.lang("scale"), UICrowdPanel.VALUE_WIDTH, UIValues.trackpad(() -> this.variant.scale).limit(0.01D, 100D))
        );
        this.actions = new UIActionsConfigEditor(() -> this.variant.actions.preNotify(), () -> this.variant.actions.postNotify());
        this.copy = new UIButton(CrowdKeys.lang("models.copy_actions"), (b) -> this.copyActions());
        this.copy.tooltip(CrowdKeys.lang("models.copy_actions.tooltip"));
        this.hint = new UIText(CrowdKeys.lang("models.vanilla"));
        this.fields = UI.column();

        this.options.add(UI.row(UI.label(CrowdKeys.lang("models")), add, this.remove), this.list, this.fields);
    }

    private void addVariant()
    {
        this.form.variants.addVariant();
        this.fillList(this.form.variants.getAllTyped().size() - 1);
        this.openForms(false);
    }

    private void removeVariant()
    {
        if (this.variant != null)
        {
            int index = this.form.variants.getAllTyped().indexOf(this.variant);

            this.form.variants.removeVariant(this.variant);
            this.fillList(Math.min(index, this.form.variants.getAllTyped().size() - 1));
        }
    }

    private void openForms(boolean editing)
    {
        CrowdVariant variant = this.variant;

        if (variant == null)
        {
            return;
        }

        /* Over the whole editor, which is a form palette itself: hence the "ignore" */
        UIFormPalette palette = UIFormPalette.open(this.editor.editor, editing, variant.getForm(), true, (picked) ->
        {
            Form form = FormUtils.copy(picked);
            boolean another = getModel(form) != getModel(variant.getForm());

            variant.setForm(form);

            if (another)
            {
                variant.actions.set(new ActionsConfig());
            }

            if (this.variant == variant)
            {
                this.fillList(this.form.variants.getAllTyped().indexOf(variant));
            }
        });

        if (palette != null)
        {
            palette.updatable();
        }
    }

    private void copyActions()
    {
        for (CrowdVariant variant : this.form.variants.getAllTyped())
        {
            if (variant == this.variant) continue;

            ActionsConfig config = new ActionsConfig();

            config.copy(this.variant.actions.get());
            variant.actions.set(config);
        }
    }

    private void fillList(int index)
    {
        List<String> names = new ArrayList<>();
        int i = 1;

        for (CrowdVariant variant : this.form.variants.getAllTyped())
        {
            Form form = variant.getForm();
            String name = form == null ? "-" : form instanceof ModelForm model && form.name.get().isEmpty() ? model.model.get() : form.getDisplayName();

            /* The list tells its elements apart by their text */
            names.add(i + ". " + name);
            i += 1;
        }

        this.list.setList(names);
        this.list.update();
        this.list.setIndex(index);
        this.setVariant(index);
    }

    private void setVariant(int index)
    {
        List<CrowdVariant> variants = this.form.variants.getAllTyped();

        this.variant = index >= 0 && index < variants.size() ? variants.get(index) : null;
        this.fields.removeAll();
        this.remove.setEnabled(this.variant != null);

        if (this.variant == null)
        {
            this.fields.add(new UIText(CrowdKeys.lang("models.empty")));
        }
        else
        {
            ModelInstance model = getModel(this.variant.getForm());

            this.pick.setForm(this.variant.getForm());
            this.fields.add(this.pick, this.numbers);

            if (model != null && !model.getAnimations().animations.isEmpty())
            {
                this.fillActions((ModelForm) this.variant.getForm(), model);
                this.fields.add(this.actions, this.copy);
            }
            else if (this.variant.getForm() != null)
            {
                this.fields.add(this.hint);
            }
        }

        this.options.resize();
    }

    /** Write down the guesses, so the list shows what is going to be played. */
    private void fillActions(ModelForm form, ModelInstance model)
    {
        ActionsConfig config = this.variant.actions.get();
        List<String> modes = new ArrayList<>();

        for (CrowdMode mode : CrowdMode.values())
        {
            ActionConfig own = config.actions.get(mode.id);

            if (own == null || own.name.equals(mode.id) && model.getAnimations().get(own.name) == null)
            {
                config.actions.put(mode.id, CrowdAnimations.get(form, this.variant, model.getAnimations(), mode).copy());
            }

            modes.add(mode.id);
        }

        this.actions.setConfigs(config, model.getAnimations().animations.keySet(), modes);
    }

    private static ModelInstance getModel(Form form)
    {
        return form instanceof ModelForm model ? ModelFormRenderer.getModel(model) : null;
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

        this.fillList(form.variants.getAllTyped().isEmpty() ? -1 : 0);
    }
}
