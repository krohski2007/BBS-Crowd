package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.sim.CrowdArea;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

public class CrowdAreaRenderer extends CrowdMarkerRenderer<CrowdAreaForm>
{
    private static final float EDGE = 0.04F;

    public CrowdAreaRenderer(CrowdAreaForm form)
    {
        super(form);
    }

    @Override
    protected int getColor()
    {
        return CrowdGuides.getAreaColor(this.form.type.get());
    }

    @Override
    protected void renderMarker(MatrixStack stack)
    {
        int color = this.getColor();
        float alpha = this.form.enabled.get() ? 1F : 0.35F;
        float x = this.form.sizeX.get() / 2F;
        float y = this.form.sizeY.get();
        float z = this.form.sizeZ.get() / 2F;

        if (this.form.type.get() != CrowdArea.DANGER)
        {
            /* The floor stays behind the NPCs standing on it */
            BufferBuilder floor = CrowdGuides.begin();

            CrowdGuides.box(floor, stack, -x, 0.02F, -z, x, 0.03F, z, color, alpha * 0.22F);
            CrowdGuides.end(floor, true);
        }

        BufferBuilder builder = CrowdGuides.begin();

        CrowdGuides.box(builder, stack, -0.15F, 0F, -0.15F, 0.15F, 0.3F, 0.15F, color, alpha);

        if (this.form.type.get() == CrowdArea.DANGER)
        {
            /* Only the distance matters for danger */
            float radius = this.form.radius.get();
            int segments = 48;

            for (int i = 0; i < segments; i++)
            {
                stack.push();
                stack.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(i * 360F / segments));

                float half = (float) (radius * Math.tan(Math.PI / segments));

                CrowdGuides.box(builder, stack, radius - EDGE, 0.02F, -half, radius + EDGE, 0.1F, half, color, alpha);
                stack.pop();
            }
        }
        else
        {
            for (int i = 0; i < 2; i++)
            {
                float h = i * y;

                CrowdGuides.box(builder, stack, -x - EDGE, h - EDGE, -z - EDGE, x + EDGE, h + EDGE, -z + EDGE, color, alpha);
                CrowdGuides.box(builder, stack, -x - EDGE, h - EDGE, z - EDGE, x + EDGE, h + EDGE, z + EDGE, color, alpha);
                CrowdGuides.box(builder, stack, -x - EDGE, h - EDGE, -z, -x + EDGE, h + EDGE, z, color, alpha);
                CrowdGuides.box(builder, stack, x - EDGE, h - EDGE, -z, x + EDGE, h + EDGE, z, color, alpha);

                float side = i == 0 ? -z : z;

                CrowdGuides.box(builder, stack, -x - EDGE, 0F, side - EDGE, -x + EDGE, y, side + EDGE, color, alpha);
                CrowdGuides.box(builder, stack, x - EDGE, 0F, side - EDGE, x + EDGE, y, side + EDGE, color, alpha);
            }
        }

        CrowdGuides.end(builder);
    }

    /** The middle and the edges on the ground, so that what is inside of the box can still be clicked. */
    @Override
    protected void renderPicking(MatrixStack stack)
    {
        CrowdGuides.pickBox(stack, -0.3F, 0F, -0.3F, 0.3F, 0.5F, 0.3F);

        if (this.form.type.get() != CrowdArea.DANGER)
        {
            float x = this.form.sizeX.get() / 2F;
            float z = this.form.sizeZ.get() / 2F;
            float edge = 0.12F;

            CrowdGuides.pickBox(stack, -x - edge, 0F, -z - edge, x + edge, edge * 2F, -z + edge);
            CrowdGuides.pickBox(stack, -x - edge, 0F, z - edge, x + edge, edge * 2F, z + edge);
            CrowdGuides.pickBox(stack, -x - edge, 0F, -z, -x + edge, edge * 2F, z);
            CrowdGuides.pickBox(stack, x - edge, 0F, -z, x + edge, edge * 2F, z);
        }
    }
}
