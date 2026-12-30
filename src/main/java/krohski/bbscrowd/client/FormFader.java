package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.resources.Link;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Takes a form away pixel by pixel, together with everything it holds or wears. */
public class FormFader
{
    private final Form form;

    /** The texture of everything that is fading, and what was set on the form itself before that */
    private final Map<ModelForm, Link> textures = new IdentityHashMap<>();
    private final Map<ModelForm, Link> worn = new IdentityHashMap<>();
    private final Set<Form> hidden = Collections.newSetFromMap(new IdentityHashMap<>());
    private float last = 1F;

    public FormFader(Form form)
    {
        this.form = form;
    }

    /** Take away as much of it as there is supposed to be missing. */
    public void fade(float fade)
    {
        /* Nothing to look for in all those who are just there, which is nearly everyone */
        if (fade >= 1F && this.last >= 1F) return;

        this.last = fade;
        this.fade(this.form, fade);
    }

    private void fade(Form form, float fade)
    {
        if (form instanceof ModelForm model)
        {
            Link texture = this.textures.get(model);

            if (texture == null && fade < 1F)
            {
                ModelInstance instance = ModelFormRenderer.getModel(model);

                texture = model.texture.get() != null ? model.texture.get() : instance == null ? null : instance.getTexture();

                if (texture != null)
                {
                    this.textures.put(model, texture);
                    this.worn.put(model, model.texture.get());
                }
            }

            if (texture != null)
            {
                Link wanted = fade < 1F ? CrowdDissolve.get(texture, fade) : this.worn.get(model);

                if (!Objects.equals(model.texture.get(), wanted)) model.texture.set(wanted);
                if (fade >= 1F) this.textures.remove(model);
            }
        }
        else if (form != this.form)
        {
            /* What isn't a model can't dissolve, so it goes halfway through */
            if (fade <= 0.5F && form.visible.get())
            {
                form.visible.set(false);
                this.hidden.add(form);
            }
            else if (fade > 0.5F && this.hidden.remove(form))
            {
                form.visible.set(true);
            }
        }

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() != null) this.fade(part.getForm(), fade);
        }
    }

    /** The same place in the same film always gets the same one. */
    public static long createSeed(int seed, int index, int generation)
    {
        return CrowdAgent.mix(seed * 0x5851F42D4C957F2DL + index * 0x14057B7EF767814FL + generation * 0x2545F4914F6CDD1DL + 77L);
    }
}
