package krohski.bbscrowd.client;

import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.renderers.FormRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.framework.UIContext;
import net.minecraft.client.util.math.MatrixStack;

/** The things a crowd, the traffic or a fight is set up with: seen and clicked while editing, and nothing at all otherwise. */
public abstract class CrowdMarkerRenderer <T extends Form> extends FormRenderer<T>
{
    public CrowdMarkerRenderer(T form)
    {
        super(form);
    }

    @Override
    protected void renderInUI(UIContext context, int x1, int y1, int x2, int y2)
    {
        context.batcher.icon(this.form.getIcon(), 0xff000000 | this.getColor(), (x1 + x2) / 2F, (y1 + y2) / 2F, 0.5F, 0.5F);
    }

    @Override
    protected void render3D(FormRenderingContext context)
    {
        if (!this.isVisible(context))
        {
            return;
        }

        if (context.isPicking())
        {
            CrowdGuides.beginPicking();
            this.renderPicking(context.stack);
            CrowdGuides.endPicking(() -> CrowdGuides.setPicker((program) -> this.setupTarget(context, program)));
        }
        else
        {
            this.renderMarker(context.stack);
        }
    }

    /** Whether it's drawn somewhere else. */
    protected boolean isElsewhere()
    {
        return false;
    }

    private boolean isVisible(FormRenderingContext context)
    {
        if (this.isElsewhere()) return false;

        if (this.form.getParentForm() != null && FormUtilsClient.getRenderer(this.form.getParentForm()) instanceof StageRenderer<?, ?> renderer)
        {
            return renderer.areGuidesVisible(context);
        }

        return context.modelRenderer && !context.ui && !BBSRendering.isIrisShadowPass();
    }

    protected abstract int getColor();

    protected abstract void renderMarker(MatrixStack stack);

    protected abstract void renderPicking(MatrixStack stack);
}
