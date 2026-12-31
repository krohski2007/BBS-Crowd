package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.TrafficSpotForm;
import krohski.bbscrowd.sim.TrafficInput;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

public class TrafficSpotRenderer extends CrowdMarkerRenderer<TrafficSpotForm>
{
    public TrafficSpotRenderer(TrafficSpotForm form)
    {
        super(form);
    }

    @Override
    protected int getColor()
    {
        return switch (this.form.type.get())
        {
            case TrafficInput.STOP -> 0x2fc4b2;
            case TrafficInput.CRASH -> 0xff5a3c;
            default -> 0xf2f0ea;
        };
    }

    @Override
    protected void renderMarker(MatrixStack stack)
    {
        BufferBuilder builder = CrowdGuides.begin();
        int color = this.getColor();
        float alpha = this.form.enabled.get() ? 1F : 0.35F;

        /* A sign on a pole, higher than the points of the road */
        CrowdGuides.box(builder, stack, -0.03F, 0F, -0.03F, 0.03F, 1.4F, 0.03F, 0xffffff, 0.9F * alpha);
        CrowdGuides.box(builder, stack, -0.3F, 1.37F, -0.3F, 0.3F, 1.97F, 0.3F, 0x000000, 0.8F * alpha);
        CrowdGuides.box(builder, stack, -0.26F, 1.41F, -0.26F, 0.26F, 1.93F, 0.26F, color, alpha);

        if (this.form.type.get() == TrafficInput.CRASH)
        {
            CrowdGuides.box(builder, stack, -0.05F, 1.62F, -0.29F, 0.05F, 1.86F, 0.29F, 0x2a0f0a, alpha);
            CrowdGuides.box(builder, stack, -0.05F, 1.48F, -0.29F, 0.05F, 1.56F, 0.29F, 0x2a0f0a, alpha);
        }
        else if (this.form.type.get() == TrafficInput.CROSSWALK)
        {
            for (int i = -1; i <= 1; i++) CrowdGuides.box(builder, stack, i * 0.16F - 0.045F, 1.47F, -0.29F, i * 0.16F + 0.045F, 1.87F, 0.29F, 0x22262a, alpha);
        }
        else
        {
            CrowdGuides.box(builder, stack, -0.17F, 1.55F, -0.29F, 0.17F, 1.8F, 0.29F, 0xf2f4f4, alpha);
        }

        CrowdGuides.end(builder);
    }

    @Override
    protected void renderPicking(MatrixStack stack)
    {
        CrowdGuides.pickBox(stack, -0.35F, 0F, -0.35F, 0.35F, 2F, 0.35F);
    }
}
