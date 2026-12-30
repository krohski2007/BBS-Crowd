package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.CrowdForm;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.ui.utils.values.UIValues;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/** How the crowd behaves. */
public class UICrowdPanel extends UIFormPanel<CrowdForm>
{
    static final int VALUE_WIDTH = 64;

    private final UICirculate behavior;

    public UICrowdPanel(UIForm editor)
    {
        super(editor);

        this.behavior = new UICirculate((b) -> this.form.behavior.set(b.getValue()));
        this.behavior.addLabel(CrowdKeys.lang("behavior.walk"));
        this.behavior.addLabel(CrowdKeys.lang("behavior.wander"));
        this.behavior.addLabel(CrowdKeys.lang("behavior.stand"));
        this.behavior.tooltip(CrowdKeys.lang("behavior.tooltip"));

        UITrackpad seed = UIValues.trackpad(() -> this.form.seed);
        UIIcon shuffle = new UIIcon(Icons.REFRESH, (b) -> this.form.seed.set(ThreadLocalRandom.current().nextInt(100000)));

        seed.integer();
        seed.tooltip(CrowdKeys.lang("seed.tooltip"));
        shuffle.tooltip(CrowdKeys.lang("seed.shuffle"));

        this.options.add(
            number("count", () -> this.form.count),
            this.behavior,
            UI.labelRow(CrowdKeys.lang("seed"), UI.row(seed, shuffle)),
            toggle("run", () -> this.form.run),
            toggle("gather", () -> this.form.gather),
            toggle("panic", () -> this.form.panic)
        );

        UISection speed = this.section(CrowdKeys.lang("section.speed"), "bbscrowd.speed", true);
        UISection talking = this.section(CrowdKeys.lang("section.talking"), "bbscrowd.talking", true);
        UISection looks = this.section(CrowdKeys.lang("section.looks"), "bbscrowd.looks", false);

        speed.fields.add(
            number("walk_speed", () -> this.form.walkSpeed),
            number("run_speed", () -> this.form.runSpeed),
            number("speed_variation", () -> this.form.speedVariation),
            number("animation_speed", () -> this.form.animationSpeed)
        );
        talking.fields.add(
            number("talk_chance", () -> this.form.talkChance),
            number("talk_min", () -> this.form.talkMin),
            number("talk_max", () -> this.form.talkMax),
            number("talk_group", () -> this.form.talkGroup),
            number("stop_chance", () -> this.form.stopChance)
        );
        looks.fields.add(
            number("spacing", () -> this.form.spacing),
            number("radius", () -> this.form.radius),
            number("size_variation", () -> this.form.sizeVariation),
            number("render_distance", () -> this.form.renderDistance),
            toggle("ground", () -> this.form.ground),
            toggle("shadows", () -> this.form.shadows)
        );

        this.options.add(speed, talking, looks);
    }

    static UIElement number(String key, Supplier<? extends BaseValueNumber<?>> value)
    {
        UITrackpad trackpad = UIValues.trackpad(value);
        String tooltip = "bbscrowd." + key + ".tooltip";

        limit(trackpad, key);
        trackpad.tooltip(mchorse.bbs_mod.l10n.L10n.lang(tooltip));

        return UI.labelRow(CrowdKeys.lang(key), VALUE_WIDTH, trackpad);
    }

    static UIElement toggle(String key, Supplier<ValueBoolean> value)
    {
        UIElement toggle = UIValues.toggle(CrowdKeys.lang(key), value);

        toggle.tooltip(CrowdKeys.lang(key + ".tooltip"));

        return toggle;
    }

    /** The form isn't there yet when the panel is made, so limits come from a blank one. */
    private static void limit(UITrackpad trackpad, String key)
    {
        BaseValue value = BLANK.get(key);

        if (value == null) value = BLANK.get("crowd_" + key);

        if (value instanceof ValueInt integer) trackpad.limit(integer);
        else if (value instanceof ValueFloat number) trackpad.limit(number);
    }

    private static final CrowdForm BLANK = new CrowdForm();

    @Override
    protected float getDefaultOptionsWidth()
    {
        return 0.28F;
    }

    @Override
    public void startEdit(CrowdForm form)
    {
        super.startEdit(form);

        this.behavior.setValue(form.behavior.get());
    }
}
