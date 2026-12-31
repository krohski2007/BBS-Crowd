package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.TrafficCar;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Draws the cars of the police, with their sirens on, and whatever they are after. */
public class Patrol
{
    static void render(StageRenderer<?, ?> owner, StageFrame frame, TrafficCar car, VehicleBody body, Glow glow, boolean smooth, boolean dark, boolean police)
    {
        float between = frame.between;
        float fade = Lerps.lerp(car.prevFade, car.fade, between);

        if (fade <= 0.02F) return;

        MatrixStack stack = frame.stack;
        double x = Lerps.lerp(car.prevX, car.x, between);
        double y = Lerps.lerp(car.prevY, car.y, between);
        double z = Lerps.lerp(car.prevZ, car.z, between);
        float yaw = Lerps.lerp(car.prevYaw, car.yaw, between);

        frame.push(x, y, z);

        boolean visible = frame.isVisible(6F);

        if (!visible || frame.picking)
        {
            if (visible)
            {
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                CrowdGuides.pickBox(stack, -0.9F, 0F, -2F, 0.9F, 1.5F, 2F);
            }

            stack.pop();

            return;
        }

        stack.pop();
        TrafficFormRenderer.drawShadows(frame, body, x, y, z, yaw, fade);
        frame.push(x, y, z);
        stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-Lerps.lerp(car.prevPitch, car.pitch, between)));
        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(Lerps.lerp(car.prevRoll, car.roll, between)));
        body.siren = police;
        body.update(frame.tick, Lerps.lerp(car.prevWay, car.way, between), Lerps.lerp(car.prevSteer, car.steer, between), Lerps.lerp(car.prevBrake, car.brake, between) > 0.5F, frame.world);

        if (!smooth) body.fader.fade(fade);

        body.render(frame, () -> owner.renderOne(frame, body.form, body.entity, frame.getLight(x, y + 0.5D, z), frame.context.overlay, smooth && fade < 1F ? StageRenderer.mulAlpha(frame.context.color, fade) : frame.context.color));

        if (!frame.shadowPass)
        {
            if (dark) TrafficFormRenderer.addHeadlights(glow, body, fade, true);
            if (police) addSiren(glow, body, frame.tick, fade, dark);
        }

        stack.pop();
    }

    /** The flashes on the roof, and at night all around the car. */
    private static void addSiren(Glow glow, VehicleBody body, int tick, float fade, boolean dark)
    {
        for (int i = 0; i < 2; i++)
        {
            if (!VehicleBody.isFlashing(tick, i, body.getOffset())) continue;

            int color = i == 0 ? 0xff2a20 : 0x2a6cff;
            float x = i == 0 ? -0.38F : 0.38F;

            glow.addHalo(x, 1.66F, 0F, dark ? 1.5F : 0.8F, color, (dark ? 0.75F : 0.5F) * fade);

            if (dark) glow.addPool(x * 3F, 0.05F, 0F, 5F, 5F, color, 0.28F * fade);
        }
    }
}
