package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdPlaceForm;
import krohski.bbscrowd.sim.Place;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

/** The outline of a stall or a table on the floor. What stands there is drawn by the crowd. */
public class CrowdPlaceRenderer extends CrowdMarkerRenderer<CrowdPlaceForm>
{
    private static final int COLOR = 0xf0c060;
    /** How far they reach from the middle: to the sides, to the front and to the back */
    private static final float[][] SIZES = {{1.55F, 0.9F, 1.4F}, {1.3F, 1.05F, 1.05F}, {0.6F, 0.6F, 0.6F}, {1.75F, 0.5F, 2F}, {1.9F, 1.9F, 1.9F}, {0.4F, 0.4F, 0.4F}};

    public CrowdPlaceRenderer(CrowdPlaceForm form)
    {
        super(form);
    }

    @Override
    protected int getColor()
    {
        return COLOR;
    }

    @Override
    protected void renderMarker(MatrixStack stack)
    {
        float[] size = SIZES[this.form.type.get()];
        BufferBuilder builder = CrowdGuides.begin();

        CrowdGuides.box(builder, stack, -size[0], 0.01F, -size[1] - 0.04F, size[0], 0.06F, -size[1] + 0.04F, COLOR, 1F);
        CrowdGuides.box(builder, stack, -size[0], 0.01F, size[2] - 0.04F, size[0], 0.06F, size[2] + 0.04F, COLOR, 0.8F);
        CrowdGuides.box(builder, stack, -size[0] - 0.04F, 0.01F, -size[1], -size[0] + 0.04F, 0.06F, size[2], COLOR, 0.8F);
        CrowdGuides.box(builder, stack, size[0] - 0.04F, 0.01F, -size[1], size[0] + 0.04F, 0.06F, size[2], COLOR, 0.8F);

        /* Where the front is */
        if (this.form.type.get() != Place.CAMPFIRE && this.form.type.get() != Place.BARREL)
        {
            for (int i = 0; i < 4; i++)
            {
                float half = 0.28F - i * 0.07F;
                float z = -size[1] - 0.1F - i * 0.07F;

                CrowdGuides.box(builder, stack, -half, 0.01F, z - 0.07F, half, 0.06F, z, COLOR, 1F);
            }
        }

        CrowdGuides.end(builder);
    }

    @Override
    protected void renderPicking(MatrixStack stack)
    {
        float[] size = SIZES[this.form.type.get()];

        CrowdGuides.pickBox(stack, -size[0], 0F, -size[1], size[0], this.form.type.get() == Place.STALL ? 2.5F : 1.1F, size[2]);
    }
}
