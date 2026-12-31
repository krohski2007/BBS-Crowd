package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdAnimations;
import krohski.bbscrowd.client.CrowdDownloads;
import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.client.CrowdModels;
import krohski.bbscrowd.client.CrowdSkins;
import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.forms.CrowdVariants;
import krohski.bbscrowd.sim.CrowdMode;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.animation.ActionConfig;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.UINestedEdit;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.input.list.UIStringList;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlay;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIPromptOverlayPanel;
import mchorse.bbs_mod.ui.framework.elements.utils.UILabel;
import mchorse.bbs_mod.ui.framework.elements.utils.UIText;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.UIUtils;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.ui.utils.pose.UIActionsConfigEditor;
import mchorse.bbs_mod.ui.utils.values.UIValues;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Who a crowd is made of, and which of their animations is which. Fights and the traffic have it as
 * well, with what matters to them.
 */
public class UICrowdModelsPanel <T extends Form> extends UIFormPanel<T>
{
    public enum Kind
    {
        CROWD, FIGHT, TRAFFIC, CHASE
    }

    private final Function<T, CrowdVariants> variants;
    private final Kind kind;
    private final UICirculate side;
    private final UIElement size;

    private UIStringList list;
    private final UIIcon remove;
    private final UIElement fields;
    private final UINestedEdit pick;
    private final UIElement numbers;
    private final UIActionsConfigEditor actions;
    private final UIElement copy;
    private final UIText hint;
    private final UICirculate skins;
    private final UISection folder;
    private final UILabel count;

    private CrowdVariant variant;

    public UICrowdModelsPanel(UIForm editor, Function<T, CrowdVariants> variants, Kind kind)
    {
        super(editor);

        this.variants = variants;
        this.kind = kind;
        this.side = UICrowdPanel.circulate(kind == Kind.CHASE ? "variant_role" : "variant_side", (v) -> this.variant.side.set(v), "both", "a", "b");
        this.size = UI.column(
            UI.labelRow(CrowdKeys.lang("vehicle_length"), UICrowdPanel.VALUE_WIDTH, UIValues.trackpad(() -> this.variant.length).limit(0.2D, 40D)),
            UI.labelRow(CrowdKeys.lang("vehicle_width"), UICrowdPanel.VALUE_WIDTH, UIValues.trackpad(() -> this.variant.width).limit(0.2D, 10D)),
            new UIText(CrowdKeys.lang("vehicle_hint"))
        );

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
        this.skins = UICrowdPanel.circulate("skins", (v) -> this.variant.skins.set(v), "off", "all", "wide", "slim");

        UIButton players = new UIButton(CrowdKeys.lang("skins.add_players"), (b) -> this.addPlayers());

        players.tooltip(CrowdKeys.lang("skins.add_players.tooltip"));

        this.folder = this.section(CrowdKeys.lang("section.skins"), "bbscrowd.skins", true);
        this.count = UI.label(IKey.EMPTY);
        this.folder.fields.add(
            this.count,
            button("skins.open", () -> UIUtils.openFolder(CrowdSkins.getFolder())),
            button("skins.download", this::downloadRandom),
            button("skins.players", this::downloadPlayers),
            button("skins.paint", () ->
            {
                CrowdSkins.paint(20);
                this.updateCount();
            })
        );

        this.options.add(UI.row(UI.label(CrowdKeys.lang(kind == Kind.TRAFFIC ? "vehicles" : "models")), add, this.remove), this.list, this.fields);

        if (kind != Kind.TRAFFIC) this.options.add(players, this.folder);
    }

    private CrowdVariants getVariants()
    {
        return this.variants.apply(this.form);
    }

    private static UIButton button(String key, Runnable action)
    {
        UIButton button = new UIButton(CrowdKeys.lang(key), (b) -> action.run());

        button.tooltip(CrowdKeys.lang(key + ".tooltip"));

        return button;
    }

    /** The two player models, each with the skins that were made for it. */
    private void addPlayers()
    {
        for (boolean slim : new boolean[] {false, true})
        {
            CrowdVariant variant = this.getVariants().addVariant();
            ModelForm model = new ModelForm();
            CrowdSkins.Skin skin = CrowdSkins.pick(slim ? CrowdVariant.SKINS_SLIM : CrowdVariant.SKINS_WIDE, 1L);

            model.model.set(slim ? CrowdModels.SLIM : CrowdModels.WIDE);

            if (skin != null) model.texture.set(skin.link());

            variant.setForm(model);
            variant.skins.set(slim ? CrowdVariant.SKINS_SLIM : CrowdVariant.SKINS_WIDE);
        }

        this.fillList(this.getVariants().getAllTyped().size() - 1);
    }

    private void downloadRandom()
    {
        if (CrowdDownloads.isBusy()) return;

        this.getContext().notifyInfo(CrowdKeys.lang("skins.downloading"));
        CrowdDownloads.downloadRandom(24, this::finish);
    }

    private void downloadPlayers()
    {
        UIOverlay.addOverlay(this.getContext(), new UIPromptOverlayPanel(CrowdKeys.lang("skins.players"), CrowdKeys.lang("skins.players.message"), (text) ->
        {
            List<String> names = Arrays.stream(text.split("[,\\s]+")).filter((name) -> !name.isBlank()).toList();

            if (names.isEmpty() || CrowdDownloads.isBusy()) return;

            this.getContext().notifyInfo(CrowdKeys.lang("skins.downloading"));
            CrowdDownloads.downloadPlayers(names, this::finish);
        }));
    }

    private void finish(int count, Exception error)
    {
        MinecraftClient.getInstance().execute(() ->
        {
            CrowdSkins.refresh();
            this.updateCount();

            if (this.getContext() == null) return;

            if (count == 0 && error != null) this.getContext().notifyError(CrowdKeys.lang("skins.failed"));
            else this.getContext().notifySuccess(CrowdKeys.lang("skins.downloaded").format(count));
        });
    }

    private void updateCount()
    {
        this.count.label = CrowdKeys.lang("skins.count").format(CrowdSkins.count(CrowdVariant.SKINS_WIDE), CrowdSkins.count(CrowdVariant.SKINS_SLIM));
    }

    private void addVariant()
    {
        this.getVariants().addVariant();
        this.fillList(this.getVariants().getAllTyped().size() - 1);
        this.openForms(false);
    }

    private void removeVariant()
    {
        if (this.variant != null)
        {
            int index = this.getVariants().getAllTyped().indexOf(this.variant);

            this.getVariants().removeVariant(this.variant);
            this.fillList(Math.min(index, this.getVariants().getAllTyped().size() - 1));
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
                this.fillList(this.getVariants().getAllTyped().indexOf(variant));
            }
        });

        if (palette != null)
        {
            palette.updatable();
        }
    }

    private void copyActions()
    {
        for (CrowdVariant variant : this.getVariants().getAllTyped())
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

        for (CrowdVariant variant : this.getVariants().getAllTyped())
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
        List<CrowdVariant> variants = this.getVariants().getAllTyped();

        this.variant = index >= 0 && index < variants.size() ? variants.get(index) : null;
        this.fields.removeAll();
        this.remove.setEnabled(this.variant != null);

        if (this.variant == null)
        {
            this.fields.add(new UIText(CrowdKeys.lang(this.kind == Kind.TRAFFIC ? "vehicles.empty" : this.kind == Kind.FIGHT ? "models.empty_fight" : this.kind == Kind.CHASE ? "models.empty_chase" : "models.empty")));
        }
        else
        {
            ModelInstance model = getModel(this.variant.getForm());

            this.pick.setForm(this.variant.getForm());
            this.fields.add(this.pick, this.numbers);

            if (this.kind == Kind.TRAFFIC)
            {
                /* They have wheels instead of animations */
                this.fields.add(this.size);
                this.options.resize();

                return;
            }

            if (this.kind == Kind.FIGHT || this.kind == Kind.CHASE)
            {
                this.side.setValue(this.variant.side.get());
                this.fields.add(this.side);
            }

            if (this.variant.getForm() instanceof ModelForm)
            {
                this.skins.setValue(this.variant.skins.get());
                this.fields.add(this.skins);
            }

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

        for (CrowdMode mode : this.kind == Kind.FIGHT ? CrowdMode.FIGHTERS : this.kind == Kind.CHASE ? CrowdMode.CHASERS : CrowdMode.PEOPLE)
        {
            ActionConfig own = config.actions.get(mode.id);

            if (own == null || own.name.equals(mode.id) && model.getAnimations().get(own.name) == null)
            {
                config.actions.put(mode.id, CrowdAnimations.get(form, this.variant, model.getAnimations(), mode, null, 0).copy());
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
    public void startEdit(T form)
    {
        super.startEdit(form);

        this.updateCount();

        this.fillList(this.variants.apply(form).getAllTyped().isEmpty() ? -1 : 0);
    }
}
