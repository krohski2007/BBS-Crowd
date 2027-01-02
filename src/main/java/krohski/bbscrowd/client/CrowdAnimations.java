package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdMode;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.animation.ActionConfig;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.cubic.data.animation.Animations;
import mchorse.bbs_mod.forms.forms.ModelForm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Which of a model's animations goes with what an NPC is doing. */
public class CrowdAnimations
{
    /**
     * The model's own actions for one mode, the way BBS's animator expects them.
     *
     * @param style how the weapon is held, or null for ordinary people
     * @param pick which one of several takes on the same animation, any number
     */
    public static ActionsConfig create(ModelForm form, CrowdVariant variant, ModelInstance model, CrowdMode mode, String style, int pick, float speed)
    {
        ActionsConfig actions = new ActionsConfig();
        ActionConfig action = get(form, variant, model.getAnimations(), mode, style, pick).copy();

        action.speed *= speed;

        if (mode.once)
        {
            /* Blows are over in no time, so there is none to lose with getting there */
            action.loop = false;
            action.fade = Math.min(action.fade, 3F);
        }

        actions.copy(form.actions.get());

        /* The animator only knows standing, walking ("running") and sprinting apart */
        if (mode.moving)
        {
            actions.actions.put("running", action);
            actions.actions.put("sprinting", action.copy());
        }
        else
        {
            actions.actions.put("idle", action);
        }

        return actions;
    }

    /** What is set for the mode, or the closest thing the model has. */
    public static ActionConfig get(ModelForm form, CrowdVariant variant, Animations animations, CrowdMode mode, String style, int pick)
    {
        ActionConfig own = variant == null ? null : variant.actions.get().actions.get(mode.id);

        if (own != null && !own.name.isEmpty() && own.name.equals(get(form, null, animations, mode, null, 0).name))
        {
            /* Set to what it would have been anyway, so all the takes on it and ways to hold a weapon are fine */
            own = own.copy();
            own.name = get(form, null, animations, mode, style, pick).name;

            return own;
        }

        if (own != null && (own.name.isEmpty() || animations.get(own.name) != null))
        {
            return own;
        }

        String name = guess(animations, mode, style, pick);

        if (name != null)
        {
            return new ActionConfig(name);
        }

        return switch (mode)
        {
            case TALK, WATCH -> get(form, variant, animations, CrowdMode.IDLE, style, pick);
            case PANIC -> get(form, variant, animations, CrowdMode.RUN, style, pick);
            case REACT -> get(form, variant, animations, CrowdMode.TALK, style, pick);
            case STROLL -> get(form, variant, animations, CrowdMode.WALK, style, pick);
            case RUN ->
            {
                ActionConfig walk = get(form, variant, animations, CrowdMode.WALK, style, pick).copy();

                walk.speed *= 1.6F;

                yield walk;
            }
            case STEP -> get(form, variant, animations, CrowdMode.WALK, style, pick);
            case CHARGE -> get(form, variant, animations, CrowdMode.RUN, style, pick);
            case READY, FALL, HURT, DODGE, RISE, SURRENDER -> get(form, variant, animations, CrowdMode.IDLE, style, pick);
            case CHEER -> get(form, variant, animations, CrowdMode.REACT, style, pick);
            case ARGUE -> get(form, variant, animations, CrowdMode.TALK, style, pick);
            case SHOVE, GRAB, THROW -> get(form, variant, animations, CrowdMode.ATTACK, style, pick);
            case STUMBLE, GRABBED, HELD_HURT -> get(form, variant, animations, CrowdMode.HURT, style, pick);
            case THROWN -> get(form, variant, animations, CrowdMode.FALL, style, pick);
            case BACK_OFF, LED, ESCORT -> get(form, variant, animations, CrowdMode.WALK, style, pick);
            case HOLD, CUFF -> get(form, variant, animations, CrowdMode.READY, style, pick);
            case HELD, STARTLE, SCARED, GUARD -> get(form, variant, animations, CrowdMode.IDLE, style, pick);
            case SIT_TALK, SIT_DRINK, SIT_TOAST, RIDE, MOUNT, MOUNT_HIT -> get(form, variant, animations, CrowdMode.SIT, style, pick);
            case SIT_CALL -> get(form, variant, animations, CrowdMode.SIT, style, pick);
            case TRAY, TRAY_EMPTY -> get(form, variant, animations, CrowdMode.WALK, style, pick);
            case CALL -> get(form, variant, animations, CrowdMode.REACT, style, pick);
            case SIT, TRAY_IDLE, TAKE_ORDER, LOAD, SERVE, POUR, WIPE, MUG, DRINK, BROWSE, BUY, SELL, OFFER, FROZEN -> get(form, variant, animations, CrowdMode.IDLE, style, pick);
            case TOAST, ROAR, STRUM -> get(form, variant, animations, CrowdMode.CHEER, style, pick);
            case HAWK, MUG_TALK -> get(form, variant, animations, CrowdMode.TALK, style, pick);
            case TOSS -> get(form, variant, animations, CrowdMode.ATTACK, style, pick);
            case CUFFED -> get(form, variant, animations, CrowdMode.SURRENDER, style, pick);
            case CROUCH, AIM, ATTACK, SHOOT, BLOCK -> get(form, variant, animations, CrowdMode.READY, style, pick);
            case FIRE -> get(form, variant, animations, CrowdMode.AIM, style, pick);
            case WALK -> form.actions.get().getConfig("running");
            default -> form.actions.get().getConfig("idle");
        };
    }

    /**
     * Find an animation by the names people usually give them; null when there is none. When there
     * are "talk", "talk_2" and so on, they are different takes on it, and one of them is picked.
     */
    public static String guess(Animations animations, CrowdMode mode, String style, int pick)
    {
        String held = style == null ? mode.id : style + "_" + mode.id;
        String[] names = switch (mode)
        {
            case READY -> new String[] {held, "ready", "fight_idle", "idle_fight", "combat_idle", "idle_combat"};
            case STEP -> new String[] {held, "step"};
            case CHARGE -> new String[] {held, "charge"};
            case CHEER -> new String[] {"cheer", "victory", "win"};
            case CROUCH -> new String[] {held, "crouch", "crouching", "sneak", "sneaking"};
            case AIM -> new String[] {held, "aim", "aiming"};
            case FIRE -> new String[] {held, "fire", "shoot", "shooting"};
            /* With both hands on a gun or a bow, there are only the feet left */
            case ATTACK -> new String[] {held, "attack", "attacking", "melee", "swing", "slash", "punch", isRanged(style) ? "fists_attack_3" : "fists_attack"};
            case SHOOT -> new String[] {held, "shoot", "shooting"};
            case BLOCK -> new String[] {held, "block", "blocking", "parry", "guard", "pole_block"};
            case DODGE -> new String[] {"dodge", "evade", "roll"};
            case HURT -> new String[] {held, "hurt", "damage", "damaged", "flinch"};
            case FALL -> new String[] {held, "death", "die", "dying", "dead", "knockdown", "fall"};
            case RISE -> new String[] {"rise", "get_up", "getup", "stand_up"};
            case SURRENDER -> new String[] {"surrender", "hands_up", "handsup"};
            case ARGUE -> new String[] {"argue", "angry", "shout"};
            case STUMBLE -> new String[] {"stumble", "stagger", "knockback"};
            case SCARED -> new String[] {"scared", "afraid", "fear"};
            case GUARD -> new String[] {"guard"};
            case SHOVE, GRAB, GRABBED, THROW, THROWN, HOLD, HELD, HELD_HURT, STARTLE, BACK_OFF, CUFF, CUFFED, LED, ESCORT -> new String[] {mode.id};
            case SIT_TALK, SIT_DRINK, SIT_TOAST, DRINK, TOAST, SELL, HAWK, OFFER, BUY, BROWSE, STRUM, TRAY_IDLE, TRAY, TRAY_EMPTY, TAKE_ORDER, LOAD, SERVE, POUR, WIPE, SIT_CALL, CALL, TOSS, FROZEN, ROAR -> new String[] {mode.id};
            case SIT -> new String[] {"sit", "sitting"};
            case MUG -> new String[] {"mug"};
            case MUG_TALK -> new String[] {"mug_talk"};
            case RIDE -> new String[] {"ride_horse", "ride", "riding", "sitting"};
            case MOUNT, MOUNT_HIT -> new String[] {held, mode.id};
            case IDLE -> new String[] {"idle", "stand", "standing"};
            case WALK -> new String[] {"walk", "walking", "running"};
            case RUN -> new String[] {"run", "sprint", "sprinting"};
            case TALK -> new String[] {"talk", "talking", "chat", "speak"};
            case PANIC -> new String[] {"panic", "scared", "flee"};
            case WATCH -> new String[] {"watch", "watching"};
            case REACT -> new String[] {"react", "cheer", "clap", "wave", "laugh"};
            case STROLL -> new String[] {"walk_talk", "walk_talking", "talk_walk"};
        };

        for (String name : names)
        {
            /* One of the kicks and not all of them */
            if (name.equals("fists_attack_3") && animations.get(name) != null) return name;

            List<String> takes = new ArrayList<>();

            for (String key : animations.animations.keySet())
            {
                /* Blockbench likes to call them "animation.model.walk" */
                String last = key.substring(key.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);

                if (last.equals(name)) takes.add(0, key);
                else if (last.startsWith(name) && last.substring(name.length()).matches("_?\\d+")) takes.add(key);
            }

            if (!takes.isEmpty())
            {
                /* The plain one stays first, the order of the rest shouldn't depend on the map */
                Collections.sort(takes.subList(1, takes.size()));

                return takes.get(Math.floorMod(pick, takes.size()));
            }
        }

        return null;
    }

    private static boolean isRanged(String style)
    {
        return "bow".equals(style) || "pistol".equals(style) || "rifle".equals(style) || "staff".equals(style);
    }

    /** Whether there is an animation for just that, and not only something that comes close. */
    public static boolean has(ModelForm form, CrowdVariant variant, Animations animations, CrowdMode mode, String style)
    {
        ActionConfig own = variant == null ? null : variant.actions.get().actions.get(mode.id);

        if (own != null && animations.get(own.name) != null && !own.name.equals(get(form, null, animations, mode, null, 0).name))
        {
            return true;
        }

        return guess(animations, mode, style, 0) != null;
    }
}
