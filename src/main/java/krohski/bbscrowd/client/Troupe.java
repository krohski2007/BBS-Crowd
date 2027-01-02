package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.ModeLog;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

/** Draws a handful of people who belong to something else: the passengers of a road, and everyone in a chase. */
public class Troupe
{
    /** Makes the looks of someone. */
    public interface Wardrobe
    {
        public CrowdBody create(int index, CrowdAgent agent);
    }

    private final List<CrowdBody> bodies = new ArrayList<>();
    private final Joints joints = new Joints();

    public void clear()
    {
        this.bodies.clear();
    }

    /** The past isn't what it was. */
    public void reset()
    {
        for (CrowdBody body : this.bodies)
        {
            if (body != null) body.reset();
        }
    }

    /** @param first the number of the first one, for finding out who has been taken out */
    public void render(StageRenderer<?, ?> owner, StageFrame frame, List<CrowdAgent> agents, IntFunction<ModeLog> logs, Wardrobe wardrobe, float variation, boolean smooth, Set<String> takenOut, int first)
    {
        MatrixStack stack = frame.stack;
        float between = frame.between;

        while (this.bodies.size() < agents.size()) this.bodies.add(null);

        for (int i = 0; i < agents.size(); i++)
        {
            CrowdAgent agent = agents.get(i);
            float fade = Lerps.lerp(agent.prevFade, agent.fade, between);
            int generation = People.getGeneration(agent);

            if (agent.hiddenUntil != 0 && agent.prevFade <= 0F || fade <= 0.02F) continue;
            if (!takenOut.isEmpty() && takenOut.contains(People.getKey(first + i, generation))) continue;

            double x = Lerps.lerp(agent.prevX, agent.x, between);
            double y = Lerps.lerp(agent.prevY, agent.y, between);
            double z = Lerps.lerp(agent.prevZ, agent.z, between);

            frame.push(x, y, z);

            if (!frame.isVisible(2.5F))
            {
                stack.pop();

                continue;
            }

            if (frame.picking)
            {
                CrowdGuides.pickBox(stack, -0.3F, 0F, -0.3F, 0.3F, 1.8F, 0.3F);
                stack.pop();

                continue;
            }

            CrowdBody body = this.bodies.get(i);

            if (body == null || body.generation != generation)
            {
                body = wardrobe.create(i, agent);
                this.bodies.set(i, body);
            }

            CrowdBody shown = body;
            float scale = body.getScale(variation);
            float yaw = Lerps.lerp(agent.prevYaw, agent.yaw, between);

            frame.drawShadow(x, y, z, 0.45F * scale, fade * fade);
            body.update(agent, logs.apply(i), frame.tick, 1F, frame.world);
            body.place(x, y, z, yaw, Lerps.lerp(agent.prevHeadYaw, agent.headYaw, between), Lerps.lerp(agent.prevHeadPitch, agent.headPitch, between));
            body.trade(agent, frame.getTime());
            body.hold(agent.mode, frame.getTime(), agent.mode == CrowdMode.WATCH, Lerps.lerp(agent.prevCover, agent.cover, between));
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            stack.scale(scale, scale, scale);

            if (!smooth) body.fader.fade(fade);

            if (body.form instanceof ModelForm || fade > 0.5F)
            {
                this.joints.render(frame, body.form, () -> owner.renderOne(frame, shown.form, shown.entity, frame.getLight(x, y, z), frame.context.overlay, smooth && fade < 1F ? StageRenderer.mulAlpha(frame.context.color, fade) : frame.context.color));
            }

            stack.pop();
        }

        this.joints.finish(frame);
    }
}
