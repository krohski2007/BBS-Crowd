package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdPointForm;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

public class CrowdPointRenderer extends CrowdMarkerRenderer<CrowdPointForm>
{
    public CrowdPointRenderer(CrowdPointForm form)
    {
        super(form);
    }

    @Override
    protected int getColor()
    {
        return CrowdGuides.getRouteColor(this.form.route.get());
    }

    @Override
    protected void renderMarker(MatrixStack stack)
    {
        BufferBuilder builder = CrowdGuides.begin();
        int color = this.getColor();

        CrowdGuides.box(builder, stack, -0.03F, 0F, -0.03F, 0.03F, 0.8F, 0.03F, 0xffffff, 0.9F);
        CrowdGuides.box(builder, stack, -0.17F, 0.77F, -0.17F, 0.17F, 1.11F, 0.17F, 0x000000, 0.8F);
        CrowdGuides.box(builder, stack, -0.14F, 0.8F, -0.14F, 0.14F, 1.08F, 0.14F, color, 1F);
        CrowdGuides.end(builder);
    }

    @Override
    protected void renderPicking(MatrixStack stack)
    {
        CrowdGuides.pickBox(stack, -0.22F, 0F, -0.22F, 0.22F, 1.16F, 0.22F);
    }
}
