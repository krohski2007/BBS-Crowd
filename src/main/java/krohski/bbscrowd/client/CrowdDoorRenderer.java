package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.CrowdDoorForm;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

/** The frame of a door, which can be seen through walls. */
public class CrowdDoorRenderer extends CrowdMarkerRenderer<CrowdDoorForm>
{
    private static final int COLOR = 0xffa24d;

    public CrowdDoorRenderer(CrowdDoorForm form)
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
        BufferBuilder builder = CrowdGuides.begin();

        /* It turns to the route by itself, so it looks the same from all sides */
        for (int i = 0; i < 4; i++)
        {
            float x = i < 2 ? -0.5F : 0.5F;
            float z = i % 2 == 0 ? -0.5F : 0.5F;

            CrowdGuides.box(builder, stack, x - 0.045F, 0F, z - 0.045F, x + 0.045F, 2F, z + 0.045F, COLOR, 1F);
        }

        for (int i = 0; i < 2; i++)
        {
            float side = i == 0 ? -0.5F : 0.5F;

            CrowdGuides.box(builder, stack, -0.5F, 1.955F, side - 0.045F, 0.5F, 2.045F, side + 0.045F, COLOR, 1F);
            CrowdGuides.box(builder, stack, side - 0.045F, 1.955F, -0.5F, side + 0.045F, 2.045F, 0.5F, COLOR, 1F);
        }

        CrowdGuides.box(builder, stack, -0.14F, 0.9F, -0.14F, 0.14F, 1.18F, 0.14F, COLOR, 0.9F);
        CrowdGuides.end(builder);
    }

    @Override
    protected void renderPicking(MatrixStack stack)
    {
        CrowdGuides.pickBox(stack, -0.5F, 0F, -0.5F, 0.5F, 2F, 0.5F);
    }
}
