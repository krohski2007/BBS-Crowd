package krohski.bbscrowd.client.ui;

import krohski.bbscrowd.client.CrowdKeys;
import krohski.bbscrowd.forms.ChaseForm;
import krohski.bbscrowd.forms.CrowdForm;
import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.TrafficForm;
import krohski.bbscrowd.forms.TrafficSpotForm;
import krohski.bbscrowd.sim.CrowdInput;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.settings.values.base.BaseValueNumber;
import mchorse.bbs_mod.settings.values.core.ValueString;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.settings.values.numeric.ValueInt;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.ui.utils.values.UIValues;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** How the crowd behaves. */
public class UICrowdPanel extends UIFormPanel<CrowdForm>
{
    static final int VALUE_WIDTH = 64;

    private final UICirculate behavior;
    private final UICirculate mingle;
    private final UICirculate contact;
    private final UICirculate hallSide;
    private final UICirculate fadeStyle;
    private final UITextbox phrases;

    private final UIElement run;
    private final UIElement gather;
    private final UIElement panic;
    private final UISection lines;
    private final UISection hurry;
    private final UISection speed;
    private final UISection talking;
    private final UISection hall;
    private final UISection queue;
    private final UISection parade;
    private final UISection react;
    private final UISection coming;
    private final UISection looks;
    private final UISection star;
    private final UISection items;
    private final UISection sky;
    private final UICirculate itemStyle;
    private final UICirculate outfit;
    private final UIElement toast;
    private final UIElement drink;
    private final UIElement surround;
    private final UIElement upgrade;

    public UICrowdPanel(UIForm editor)
    {
        super(editor);

        this.behavior = circulate("behavior", (v) ->
        {
            this.form.behavior.set(v);
            this.updateFields();
        }, "walk", "wander", "stand", "queue", "parade", "hall");
        this.mingle = circulate("mingle", (v) -> this.form.mingle.set(v), "off", "dodge", "talk");
        this.outfit = circulate("crowd_outfit", (v) -> this.form.outfit.set(v), "today", "tales");
        this.contact = circulate("contact", (v) -> this.form.contact.set(v), "dodge", "bump");
        this.hallSide = circulate("hall_side", (v) -> this.form.hallSide.set(v), "both", "right", "left", "middle");
        this.fadeStyle = circulate("fade_style", (v) -> this.form.fadeStyle.set(v), "noise", "smooth", "none");
        this.phrases = new UITextbox(10000, (text) -> this.form.phrases.set(text));
        this.phrases.tooltip(CrowdKeys.lang("phrases.tooltip"));

        this.run = toggle("run", () -> this.form.run);
        this.gather = toggle("gather", () -> this.form.gather);
        this.panic = toggle("panic", () -> this.form.panic);

        this.options.add(
            number("count", () -> this.form.count),
            this.behavior,
            this.outfit,
            seed(() -> this.form.seed),
            this.mingle
        );

        this.lines = this.section(CrowdKeys.lang("section.lines"), "bbscrowd.lines", true);
        this.lines.fields.add(
            toggle("bubbles", () -> this.form.bubbles),
            UI.label(CrowdKeys.lang("phrases")),
            this.phrases
        );
        this.hurry = this.section(CrowdKeys.lang("section.hurry"), "bbscrowd.hurry", true);
        this.speed = this.section(CrowdKeys.lang("section.speed"), "bbscrowd.speed", true);
        this.talking = this.section(CrowdKeys.lang("section.talking"), "bbscrowd.talking", true);
        this.hall = this.section(CrowdKeys.lang("section.hall"), "bbscrowd.hall", true);
        this.queue = this.section(CrowdKeys.lang("section.queue"), "bbscrowd.queue", true);
        this.parade = this.section(CrowdKeys.lang("section.parade"), "bbscrowd.parade", true);
        this.react = this.section(CrowdKeys.lang("section.react"), "bbscrowd.react", true);
        this.coming = this.section(CrowdKeys.lang("section.coming"), "bbscrowd.coming", true);
        this.looks = this.section(CrowdKeys.lang("section.looks"), "bbscrowd.looks", false);
        this.star = this.section(CrowdKeys.lang("section.star"), "bbscrowd.star", true);
        this.items = this.section(CrowdKeys.lang("section.items"), "bbscrowd.items", true);
        this.sky = this.section(CrowdKeys.lang("section.sky"), "bbscrowd.sky", false);
        this.itemStyle = circulate("item_style", (v) -> this.form.itemStyle.set(v), "modern", "old");
        this.toast = toggle("toast", () -> this.form.toast);
        this.drink = number("drink", () -> this.form.drink);
        this.surround = toggle("surround", () -> this.form.surround);

        this.items.fields.add(number("items", () -> this.form.items), this.itemStyle);
        this.sky.fields.add(
            toggle("auto_sky", () -> this.form.autoSky),
            toggle("rain", () -> this.form.rain),
            number("umbrellas", () -> this.form.umbrellas),
            toggle("night", () -> this.form.night),
            number("night_share", () -> this.form.nightShare),
            toggle("lit_windows", () -> this.form.windows)
        );

        this.hurry.fields.add(
            number("hurry", () -> this.form.hurry),
            this.contact,
            number("company", () -> this.form.company)
        );
        this.speed.fields.add(
            number("walk_speed", () -> this.form.walkSpeed),
            number("run_speed", () -> this.form.runSpeed),
            number("speed_variation", () -> this.form.speedVariation),
            number("animation_speed", () -> this.form.animationSpeed)
        );
        this.talking.fields.add(
            toggle("talking", () -> this.form.talking),
            number("talk_chance", () -> this.form.talkChance),
            number("talk_min", () -> this.form.talkMin),
            number("talk_max", () -> this.form.talkMax),
            number("talk_group", () -> this.form.talkGroup),
            number("stop_chance", () -> this.form.stopChance)
        );
        this.hall.fields.add(
            this.hallSide,
            number("walkers", () -> this.form.walkers),
            number("alone_chance", () -> this.form.aloneChance),
            number("talk_group", () -> this.form.talkGroup)
        );
        this.queue.fields.add(number("queue_time", () -> this.form.queueTime), number("spacing", () -> this.form.spacing));
        this.parade.fields.add(
            number("columns", () -> this.form.columns),
            number("spacing", () -> this.form.spacing),
            number("row_gap", () -> this.form.rowGap)
        );
        this.react.fields.add(
            number("react_chance", () -> this.form.reactChance)
        );
        this.upgrade = new UIButton(CrowdKeys.lang("upgrade"), (b) ->
        {
            this.form.version.set(1);
            this.updateFields();
        });
        this.upgrade.tooltip(CrowdKeys.lang("upgrade.tooltip"));
        this.coming.fields.add(
            number("density", () -> this.form.density),
            number("leave_chance", () -> this.form.leaveChance),
            this.fadeStyle,
            number("fade_time", () -> this.form.fadeTime)
        );
        this.looks.fields.add(
            number("spacing", () -> this.form.spacing),
            number("radius", () -> this.form.radius),
            number("size_variation", () -> this.form.sizeVariation),
            number("render_distance", () -> this.form.renderDistance),
            toggle("ground", () -> this.form.ground),
            toggle("shadows", () -> this.form.shadows),
            restore(() -> this.form.takenOut)
        );
    }

    /** Only what makes a difference for what this crowd does. */
    private void updateFields()
    {
        int behavior = this.form.behavior.get();
        boolean walks = behavior == CrowdInput.WALK;
        boolean wanders = behavior == CrowdInput.WANDER;
        boolean stands = behavior == CrowdInput.STAND;
        boolean hall = behavior == CrowdInput.HALL;

        this.toast.removeFromParent();
        this.drink.removeFromParent();

        for (UIElement element : List.of(this.run, this.gather, this.panic, this.lines, this.hurry, this.speed, this.talking, this.hall, this.queue, this.parade, this.react, this.coming, this.looks, this.star, this.items, this.sky))
        {
            element.removeFromParent();
        }

        if (behavior == CrowdInput.PARADE || walks || wanders || hall) this.options.add(this.run);
        if (walks || wanders || stands || hall) this.options.add(this.gather);

        this.options.add(this.panic);

        if (this.form.parts.getAllTyped().stream().anyMatch((part) -> part.getForm() instanceof CrowdPlaceForm)) this.options.add(this.toast, this.drink);

        this.updateStar();
        this.options.add(this.star);

        if (behavior != CrowdInput.PARADE) this.options.add(this.lines);

        if (hall) this.options.add(this.hall);
        if (behavior == CrowdInput.QUEUE) this.options.add(this.queue);
        if (behavior == CrowdInput.PARADE) this.options.add(this.parade);
        if (walks || wanders || hall) this.options.add(this.hurry);
        if (walks || wanders || stands) this.options.add(this.talking);

        this.options.add(this.speed);

        if (behavior != CrowdInput.PARADE) this.options.add(this.items, this.sky, this.react, this.coming);

        this.options.add(this.looks);

        /* Only for those from an older version, which stay the way they were until then */
        this.upgrade.removeFromParent();

        if (this.form.version.get() == 0) this.looks.fields.add(this.upgrade);

        this.options.resize();
    }

    /** What to do about the star is only of interest when there is one. */
    private void updateStar()
    {
        int behavior = this.form.behavior.get();

        this.star.fields.removeAll();
        this.star.fields.add(new UIStarPicker("star", () -> this.form.star, () ->
        {
            this.updateStar();
            this.options.resize();
        }));

        if (this.form.star.get().isEmpty()) return;

        if (behavior != CrowdInput.PARADE) this.star.fields.add(toggle("star_look", () -> this.form.starLook));
        if (behavior != CrowdInput.PARADE && behavior != CrowdInput.QUEUE) this.star.fields.add(this.surround);

        this.star.fields.add(toggle("flee", () -> this.form.flee), number("star_range", () -> this.form.starRange));
    }

    /** The number that decides about everything random, with a button for another one. */
    static UIElement seed(Supplier<ValueInt> value)
    {
        UITrackpad seed = UIValues.trackpad(value);
        UIIcon shuffle = new UIIcon(Icons.REFRESH, (b) ->
        {
            int number = ThreadLocalRandom.current().nextInt(100000);

            value.get().set(number);
            seed.setValue(number);
        });

        seed.integer();
        seed.tooltip(CrowdKeys.lang("seed.tooltip"));
        shuffle.tooltip(CrowdKeys.lang("seed.shuffle"));

        return UI.labelRow(CrowdKeys.lang("seed"), UI.row(seed, shuffle));
    }

    /** A button that goes through what it can be set to. */
    static UICirculate circulate(String key, IntConsumer callback, String... labels)
    {
        UICirculate button = new UICirculate((b) -> callback.accept(b.getValue()));

        for (String label : labels)
        {
            button.addLabel(CrowdKeys.lang(key + "." + label));
        }

        button.tooltip(CrowdKeys.lang(key + ".tooltip"));

        return button;
    }

    /** Brings back those who have been given a replay of their own. */
    static UIElement restore(Supplier<ValueString> takenOut)
    {
        UIButton button = new UIButton(CrowdKeys.lang("extract.restore"), (b) -> takenOut.get().set(""));

        button.tooltip(CrowdKeys.lang("extract.restore.tooltip"));

        return button;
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
        BaseValue value = null;

        for (Form blank : BLANK)
        {
            if (value == null) value = blank.get(key);
            if (value == null) value = blank.get("crowd_" + key);
        }

        if (value instanceof ValueInt integer) trackpad.limit(integer);
        else if (value instanceof ValueFloat number) trackpad.limit(number);
    }

    private static final List<Form> BLANK = List.of(new CrowdForm(), new TrafficForm(), new FightForm(), new ChaseForm(), new TrafficSpotForm(), new CrowdPlaceForm());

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
        this.mingle.setValue(form.mingle.get());
        this.contact.setValue(form.contact.get());
        this.hallSide.setValue(form.hallSide.get());
        this.fadeStyle.setValue(form.fadeStyle.get());
        this.outfit.setValue(form.outfit.get());
        this.itemStyle.setValue(form.itemStyle.get());
        this.phrases.setText(form.phrases.get());
        this.updateFields();
    }
}
