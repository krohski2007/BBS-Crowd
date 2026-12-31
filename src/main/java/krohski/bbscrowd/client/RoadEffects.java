package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.TrafficCar;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

import java.util.ArrayList;
import java.util.List;

/** What an accident leaves in the air: sparks, bits and pieces, and smoke from below the hood. */
public class RoadEffects
{
    private static final int PUFFS = 16;
    private static final float LIFE = 46F;

    private record Wreck(TrafficCar car, double x, double y, double z, float yaw, float length, float time, float fade)
    {}

    private final StageFrame frame;
    private final List<Wreck> wrecks = new ArrayList<>();

    public RoadEffects(StageFrame frame)
    {
        this.frame = frame;
    }

    public void add(TrafficCar car, double x, double y, double z, float yaw, float length, float fade)
    {
        this.wrecks.add(new Wreck(car, x, y, z, yaw, length, this.frame.getTime() - car.wreckTick, fade));
    }

    private static float random(TrafficCar car, int index)
    {
        return (CrowdAgent.mix(car.wreckTick * 7919L + car.index * 131L + index * 104729L) >>> 40) / (float) (1 << 24);
    }

    public void draw()
    {
        Batch.flush();

        if (this.wrecks.isEmpty()) return;

        BufferBuilder builder = CrowdGuides.begin();
        MatrixStack stack = this.frame.stack;

        for (Wreck wreck : this.wrecks)
        {
            if (wreck.time() < 0F) continue;

            double sin = Math.sin(Math.toRadians(wreck.yaw()));
            double cos = Math.cos(Math.toRadians(wreck.yaw()));
            double hood = wreck.length() * 0.36D;
            double hx = wreck.x() - sin * hood;
            double hz = wreck.z() + cos * hood;

            this.drawPieces(builder, stack, wreck);

            /* One puff after another, each of them on its way up for a while */
            for (int i = 0; i < PUFFS; i++)
            {
                float at = wreck.time() - 6F - i * LIFE / PUFFS;

                if (at < 0F) continue;

                int round = (int) (at / LIFE);
                float progress = at / LIFE - round;
                int seed = round * 31 + i * 7;
                /* Less and less of it */
                float strength = Math.max(0.35F, 1F - round * 0.12F) * wreck.fade();
                float size = (0.09F + progress * 0.34F) * (0.7F + random(wreck.car(), seed) * 0.6F);
                float sway = (random(wreck.car(), seed + 1) - 0.5F) * 0.9F;
                float drift = (random(wreck.car(), seed + 2) - 0.5F) * 0.7F + progress * 0.5F;
                int shade = 70 + (int) (random(wreck.car(), seed + 3) * 60F + progress * 50F);

                this.frame.push(hx + sway * (0.4F + progress), wreck.y() + 0.85D + progress * 2.7D, hz + drift * (0.3F + progress));
                CrowdGuides.box(builder, stack, -size, -size, -size, size, size, size, shade << 16 | shade << 8 | shade + 4, 0.5F * strength * (1F - progress) * Math.min(1F, progress * 8F));
                stack.pop();
            }
        }

        CrowdGuides.end(builder, true);
    }

    private void drawPieces(BufferBuilder builder, MatrixStack stack, Wreck wreck)
    {
        float time = wreck.time();

        if (time > 160F) return;

        for (int i = 0; i < 22; i++)
        {
            boolean spark = i % 2 == 0;
            float air = Math.min(time, spark ? 10F : 14F + random(wreck.car(), i * 5 + 400) * 8F);

            if (spark && time > 10F) continue;

            double angle = random(wreck.car(), i * 5 + 401) * Math.PI * 2D;
            float speed = 0.05F + random(wreck.car(), i * 5 + 402) * 0.16F;
            float up = 0.12F + random(wreck.car(), i * 5 + 403) * 0.16F;
            double height = Math.max(0.03D, 0.6D + up * air - 0.016D * air * air);
            float size = spark ? 0.035F : 0.045F + random(wreck.car(), i * 5 + 404) * 0.05F;
            float alpha = spark ? 1F - time / 10F : Math.min(1F, (160F - time) / 40F);
            int color = spark ? 0xffd27a : i % 4 == 1 ? 0x30343a : i % 4 == 3 ? 0xc9e4f0 : 0x8d9399;

            this.frame.push(wreck.x() + Math.cos(angle) * speed * air + -Math.sin(Math.toRadians(wreck.yaw())) * wreck.length() * 0.4D, wreck.y() + height, wreck.z() + Math.sin(angle) * speed * air + Math.cos(Math.toRadians(wreck.yaw())) * wreck.length() * 0.4D);
            CrowdGuides.box(builder, stack, -size, -size * 0.5F, -size, size, size * 0.5F, size, color, alpha * wreck.fade());
            stack.pop();
        }
    }
}
