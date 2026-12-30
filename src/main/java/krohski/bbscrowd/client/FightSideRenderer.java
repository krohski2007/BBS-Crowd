package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.forms.FightSideForm;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

/** A flag in the colour of the side. */
public class FightSideRenderer extends CrowdMarkerRenderer<FightSideForm>
{
    public FightSideRenderer(FightSideForm form)
    {
        super(form);
    }

    @Override
    protected int getColor()
    {
        int side = this.form.side.get();

        return FightFormRenderer.getColor(this.form.getParentForm() instanceof FightForm fight ? fight.sides[side].color.get() : side);
    }

    @Override
    protected void renderMarker(MatrixStack stack)
    {
        BufferBuilder builder = CrowdGuides.begin();

        CrowdGuides.box(builder, stack, -0.05F, 0F, -0.05F, 0.05F, 2.4F, 0.05F, 0xffffff, 0.95F);
        CrowdGuides.box(builder, stack, -0.17F, 0F, -0.17F, 0.17F, 0.12F, 0.17F, 0xffffff, 0.95F);
        CrowdGuides.box(builder, stack, 0.05F, 1.65F, -0.03F, 1.05F, 2.35F, 0.03F, this.getColor(), 1F);
        CrowdGuides.end(builder);
    }

    @Override
    protected void renderPicking(MatrixStack stack)
    {
        CrowdGuides.pickBox(stack, -0.25F, 0F, -0.25F, 0.25F, 2.4F, 0.25F);
        CrowdGuides.pickBox(stack, 0F, 1.6F, -0.1F, 1.1F, 2.4F, 0.1F);
    }
}
