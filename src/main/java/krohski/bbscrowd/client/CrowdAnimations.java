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
     * @param pick which one of several takes on the same animation, any number
     */
    public static ActionsConfig create(ModelForm form, CrowdVariant variant, ModelInstance model, CrowdMode mode, int pick, float speed)
    {
        ActionsConfig actions = new ActionsConfig();
        ActionConfig action = get(form, variant, model.getAnimations(), mode, pick).copy();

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
    public static ActionConfig get(ModelForm form, CrowdVariant variant, Animations animations, CrowdMode mode, int pick)
    {
        ActionConfig own = variant == null ? null : variant.actions.get().actions.get(mode.id);

        if (own != null && !own.name.isEmpty() && own.name.equals(guess(animations, mode, 0)))
        {
            /* Set to what it would have been anyway, so all the takes on it are fine */
            own = own.copy();
            own.name = guess(animations, mode, pick);

            return own;
        }

        if (own != null && (own.name.isEmpty() || animations.get(own.name) != null))
        {
            return own;
        }

        String name = guess(animations, mode, pick);

        if (name != null)
        {
            return new ActionConfig(name);
        }

        return switch (mode)
        {
            case TALK, WATCH -> get(form, variant, animations, CrowdMode.IDLE, pick);
            case PANIC -> get(form, variant, animations, CrowdMode.RUN, pick);
            case REACT -> get(form, variant, animations, CrowdMode.TALK, pick);
            case STROLL -> get(form, variant, animations, CrowdMode.WALK, pick);
            case RUN ->
            {
                ActionConfig walk = get(form, variant, animations, CrowdMode.WALK, pick).copy();

                walk.speed *= 1.6F;

                yield walk;
            }
            case WALK -> form.actions.get().getConfig("running");
            default -> form.actions.get().getConfig("idle");
        };
    }

    /**
     * Find an animation by the names people usually give them; null when there is none. When there
     * are "talk", "talk_2" and so on, they are different takes on it, and one of them is picked.
     */
    public static String guess(Animations animations, CrowdMode mode, int pick)
    {
        String[] names = switch (mode)
        {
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
}
