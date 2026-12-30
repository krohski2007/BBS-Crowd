package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdVariant;
import krohski.bbscrowd.sim.CrowdMode;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.animation.ActionConfig;
import mchorse.bbs_mod.cubic.animation.ActionsConfig;
import mchorse.bbs_mod.cubic.data.animation.Animations;
import mchorse.bbs_mod.forms.forms.ModelForm;

import java.util.Locale;

/** Which of a model's animations goes with what an NPC is doing. */
public class CrowdAnimations
{
    /** The model's own actions for one mode, the way BBS's animator expects them. */
    public static ActionsConfig create(ModelForm form, CrowdVariant variant, ModelInstance model, CrowdMode mode, float speed)
    {
        ActionsConfig actions = new ActionsConfig();
        ActionConfig action = get(form, variant, model.getAnimations(), mode).copy();

        action.speed *= speed;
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
    public static ActionConfig get(ModelForm form, CrowdVariant variant, Animations animations, CrowdMode mode)
    {
        ActionConfig own = variant == null ? null : variant.actions.get().actions.get(mode.id);

        if (own != null && (own.name.isEmpty() || animations.get(own.name) != null))
        {
            return own;
        }

        String name = guess(animations, mode);

        if (name != null)
        {
            return new ActionConfig(name);
        }

        return switch (mode)
        {
            case TALK, WATCH -> get(form, variant, animations, CrowdMode.IDLE);
            case PANIC -> get(form, variant, animations, CrowdMode.RUN);
            case RUN ->
            {
                ActionConfig walk = get(form, variant, animations, CrowdMode.WALK).copy();

                walk.speed *= 1.6F;

                yield walk;
            }
            case WALK -> form.actions.get().getConfig("running");
            default -> form.actions.get().getConfig("idle");
        };
    }

    /** Find an animation by the names people usually give them; null when there is none. */
    public static String guess(Animations animations, CrowdMode mode)
    {
        String[] names = switch (mode)
        {
            case IDLE -> new String[] {"idle", "stand", "standing"};
            case WALK -> new String[] {"walk", "walking", "running"};
            case RUN -> new String[] {"run", "sprint", "sprinting"};
            case TALK -> new String[] {"talk", "talking", "chat", "speak"};
            case PANIC -> new String[] {"panic", "scared", "flee"};
            case WATCH -> new String[] {"watch", "watching", "cheer"};
        };

        for (String name : names)
        {
            for (String key : animations.animations.keySet())
            {
                /* Blockbench likes to call them "animation.model.walk" */
                String last = key.substring(key.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);

                if (last.equals(name)) return key;
            }
        }

        return null;
    }
}
