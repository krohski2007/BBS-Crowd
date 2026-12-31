package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.Lights;
import krohski.bbscrowd.sim.TrafficInput;
import krohski.bbscrowd.sim.TrafficSimulation;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.ModelForm;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stripes, traffic lights and the signs at bus stops. */
public class RoadSigns
{
    private static final int[] LIGHTS = {0x3dff7a, 0xffc23a, 0xff3b30};

    private final ModelForm stripe = Weapons.create("props", "stripe", "stripe");
    private final ModelForm stop = Weapons.create("props", "bus_stop", "bus_stop");
    /** One for each thing it can show, twice: people may walk, or they may not */
    private final ModelForm[] lights = new ModelForm[6];
    private final StubEntity stub = new StubEntity();

    /** The floor below them, as looking for it takes longer than drawing them */
    private final Map<Long, Double> floors = new HashMap<>();
    private int age;

    public RoadSigns()
    {
        for (int i = 0; i < this.lights.length; i++)
        {
            ModelForm light = Weapons.create("props", "traffic_light", "traffic_light");

            for (String bone : new String[] {"red", "yellow", "green", "stop", "walk"})
            {
                boolean on = switch (bone)
                {
                    case "red" -> i % 3 == Lights.RED;
                    case "yellow" -> i % 3 == Lights.YELLOW;
                    case "green" -> i % 3 == Lights.GREEN;
                    case "walk" -> i >= 3;
                    default -> i < 3;
                };

                light.pose.get().getOrCreate(bone).visible = on;
                light.pose.get().getOrCreate(bone).lighting = 1F;
            }

            this.lights[i] = light;
        }
    }

    private double getFloor(TrafficSimulation traffic, double x, double y, double z)
    {
        long key = Math.round(x * 4D) * 73856093L ^ Math.round(y) * 83492791L ^ Math.round(z * 4D) * 19349663L;

        return this.floors.computeIfAbsent(key, (k) -> traffic.findFloor(x, y, z));
    }

    public void render(StageRenderer<?, ?> owner, StageFrame frame, TrafficSimulation traffic, TrafficInput input, Glow glow, boolean dark)
    {
        MatrixStack stack = frame.stack;

        if (input == null || traffic.zebras.isEmpty() && input.spots.isEmpty()) return;

        /* Somebody may be building something there */
        if (this.age++ % 200 == 0) this.floors.clear();

        this.stub.setWorld(frame.world);

        double half = input.getHalfWidth();

        for (TrafficSimulation.Zebra zebra : traffic.zebras)
        {
            float yaw = (float) Math.toDegrees(Math.atan2(-zebra.dirX(), zebra.dirZ()));
            int count = Math.max(2, (int) Math.floor((half * 2D - 0.3D) / 0.98D));

            for (int i = 0; i < count; i++)
            {
                double across = (i - (count - 1) / 2D) * (half * 2D - 0.9D) / Math.max(1, count - 1);
                double x = zebra.x() - zebra.dirZ() * across;
                double z = zebra.z() + zebra.dirX() * across;
                double y = this.getFloor(traffic, x, zebra.y(), z) + 0.004D;

                frame.push(x, y, z);

                if (frame.isVisible(2F) && !frame.shadowPass)
                {
                    stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                    stack.scale(1F, 1F, (float) TrafficSimulation.STRIPES * 2F);
                    owner.renderOne(frame, this.stripe, this.stub, frame.getLight(x, y + 0.5D, z), frame.context.overlay, frame.context.color);
                }

                stack.pop();
            }

            if (!zebra.lit()) continue;

            int light = Math.max(0, traffic.getLight(zebra, frame.tick));
            boolean walk = traffic.mayWalk(zebra, frame.tick);

            for (int way : zebra.entry() == 0 ? new int[] {1, -1} : new int[] {zebra.entry()})
            {
                /* On the side they drive on, where they have to stop */
                if (input.oneWay && way < 0) continue;

                double side = (input.keepLeft ? -1D : 1D) * way * (half + 0.55D);
                double back = (TrafficSimulation.STRIPES + 0.3D) * way;
                double x = zebra.x() - zebra.dirZ() * side - zebra.dirX() * back;
                double z = zebra.z() + zebra.dirX() * side - zebra.dirZ() * back;
                double y = this.getFloor(traffic, x, zebra.y(), z);

                frame.push(x, y, z);

                if (frame.isVisible(3F))
                {
                    frame.drawShadow(x, y, z, 0.25F, 0.7F);
                    /* The lamps are on its front, and look at those who come */
                    stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw + (way > 0 ? 180F : 0F)));
                    owner.renderOne(frame, this.lights[light + (walk ? 3 : 0)], this.stub, frame.getLight(x, y + 1D, z), frame.context.overlay, frame.context.color);

                    if (dark && glow != null)
                    {
                        float height = (light == Lights.RED ? 55F : light == Lights.YELLOW ? 49F : 43F) / 16F;

                        glow.addHalo(0F, height, 0.34F, 0.75F, LIGHTS[light], 0.5F);
                    }
                }

                stack.pop();
            }
        }

        for (TrafficInput.Spot spot : input.spots)
        {
            if (spot.type() != TrafficInput.STOP || !spot.active() || spot.route() >= input.paths.size()) continue;

            double[] sample = new double[5];

            input.paths.get(spot.route()).sample(spot.at(), sample);

            double sign = spot.side() < 0D ? -1D : 1D;
            double edge = Math.max(Math.abs(spot.side()), half + 0.7D) - Math.abs(spot.side());
            double x = spot.x() + sample[3] * 2.7D - sample[4] * sign * edge;
            double z = spot.z() + sample[4] * 2.7D + sample[3] * sign * edge;
            double y = this.getFloor(traffic, x, spot.y(), z);

            frame.push(x, y, z);

            if (frame.isVisible(3F))
            {
                frame.drawShadow(x, y, z, 0.25F, 0.7F);
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) -Math.toDegrees(Math.atan2(sample[4] * sign, sample[3] * sign))));
                owner.renderOne(frame, this.stop, this.stub, frame.getLight(x, y + 1D, z), frame.context.overlay, frame.context.color);
            }

            stack.pop();
        }
    }
}
