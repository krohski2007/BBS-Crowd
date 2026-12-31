package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdAreaForm;
import krohski.bbscrowd.sim.CrowdArea;
import mchorse.bbs_mod.forms.FormUtilsClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

public class CrowdAreaRenderer extends CrowdMarkerRenderer<CrowdAreaForm>
{
    private static final float EDGE = 0.04F;
    private static final int SEGMENTS = 48;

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
    protected boolean isElsewhere()
    {
        /* With the one it follows, see StageRenderer; outside of a film there is nobody to follow */
        return !this.form.follow.get().isEmpty() && this.form.getParentForm() != null && FormUtilsClient.getRenderer(this.form.getParentForm()) instanceof StageRenderer<?, ?> renderer && renderer.getController() != null;
    }

    /** Where it takes more than being inside to be affected. */
    private boolean isRange()
    {
        return this.form.type.get() == CrowdArea.DANGER || this.form.type.get() == CrowdArea.FOCUS;
    }

    @Override
    protected void renderMarker(MatrixStack stack)
    {
        int color = this.getColor();
        float alpha = this.form.enabled.get() ? 1F : 0.35F;
        float x = this.form.sizeX.get() / 2F;
        float y = this.form.sizeY.get();
        float z = this.form.sizeZ.get() / 2F;

        if (!this.isRange())
        {
            /* The floor stays behind the NPCs standing on it */
            BufferBuilder floor = CrowdGuides.begin();

            if (this.form.round.get()) disc(floor, stack, x, color, alpha * 0.22F);
            else CrowdGuides.box(floor, stack, -x, 0.02F, -z, x, 0.03F, z, color, alpha * 0.22F);

            CrowdGuides.end(floor, true);
        }

        BufferBuilder builder = CrowdGuides.begin();

        if (this.form.type.get() == CrowdArea.FOCUS)
        {
            /* Something to see from everywhere: a cross with a light middle */
            CrowdGuides.box(builder, stack, -0.45F, -0.05F, -0.05F, 0.45F, 0.05F, 0.05F, color, alpha);
            CrowdGuides.box(builder, stack, -0.05F, -0.45F, -0.05F, 0.05F, 0.45F, 0.05F, color, alpha);
            CrowdGuides.box(builder, stack, -0.05F, -0.05F, -0.45F, 0.05F, 0.05F, 0.45F, color, alpha);
            CrowdGuides.box(builder, stack, -0.2F, -0.2F, -0.2F, 0.2F, 0.2F, 0.2F, color, alpha);
            CrowdGuides.box(builder, stack, -0.1F, -0.1F, -0.23F, 0.1F, 0.1F, 0.23F, 0x10201e, alpha);
            ring(builder, stack, this.form.radius.get(), 0F, 0.08F, color, alpha * 0.45F);
        }
        else
        {
            CrowdGuides.box(builder, stack, -0.15F, 0F, -0.15F, 0.15F, 0.3F, 0.15F, color, alpha);
        }

        if (this.form.type.get() == CrowdArea.DANGER)
        {
            /* Only the distance matters for danger */
            ring(builder, stack, this.form.radius.get(), 0.02F, 0.1F, color, alpha);
        }
        else if (this.form.round.get() && !this.isRange())
        {
            ring(builder, stack, x, 0.02F, 0.1F, color, alpha);
            ring(builder, stack, x, y - EDGE, y + EDGE, color, alpha * 0.6F);

            for (int i = 0; i < 4; i++)
            {
                stack.push();
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 90F));
                CrowdGuides.box(builder, stack, x - EDGE, 0F, -EDGE, x + EDGE, y, EDGE, color, alpha * 0.6F);
                stack.pop();
            }
        }
        else if (!this.isRange())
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

    private static void ring(BufferBuilder builder, MatrixStack stack, float radius, float y1, float y2, int color, float alpha)
    {
        float half = (float) (radius * Math.tan(Math.PI / SEGMENTS));

        for (int i = 0; i < SEGMENTS; i++)
        {
            stack.push();
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 360F / SEGMENTS));
            CrowdGuides.box(builder, stack, radius - EDGE, y1, -half, radius + EDGE, y2, half, color, alpha);
            stack.pop();
        }
    }

    private static void disc(BufferBuilder builder, MatrixStack stack, float radius, int color, float alpha)
    {
        /* Strips that don't lie on top of each other, as they are see-through */
        int strips = 24;

        for (int i = 0; i < strips; i++)
        {
            float z1 = radius * (i * 2F / strips - 1F);
            float z2 = radius * ((i + 1) * 2F / strips - 1F);
            float middle = (z1 + z2) / 2F;
            float half = (float) Math.sqrt(Math.max(0F, radius * radius - middle * middle));

            CrowdGuides.box(builder, stack, -half, 0.02F, z1, half, 0.03F, z2, color, alpha);
        }
    }

    /** The middle and the edges on the ground, so that what is inside can still be clicked. */
    @Override
    protected void renderPicking(MatrixStack stack)
    {
        float low = this.form.type.get() == CrowdArea.FOCUS ? -0.45F : 0F;

        CrowdGuides.pickBox(stack, -0.35F, low, -0.35F, 0.35F, 0.5F, 0.35F);

        if (this.isRange()) return;

        float x = this.form.sizeX.get() / 2F;
        float z = this.form.sizeZ.get() / 2F;
        float edge = 0.12F;

        if (this.form.round.get())
        {
            float half = (float) (x * Math.tan(Math.PI / SEGMENTS));

            for (int i = 0; i < SEGMENTS; i++)
            {
                stack.push();
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 360F / SEGMENTS));
                CrowdGuides.pickBox(stack, x - edge, 0F, -half, x + edge, edge * 2F, half);
                stack.pop();
            }

            return;
        }

        CrowdGuides.pickBox(stack, -x - edge, 0F, -z - edge, x + edge, edge * 2F, -z + edge);
        CrowdGuides.pickBox(stack, -x - edge, 0F, z - edge, x + edge, edge * 2F, z + edge);
        CrowdGuides.pickBox(stack, -x - edge, 0F, -z, -x + edge, edge * 2F, z);
        CrowdGuides.pickBox(stack, x - edge, 0F, -z, x + edge, edge * 2F, z);
    }
}
