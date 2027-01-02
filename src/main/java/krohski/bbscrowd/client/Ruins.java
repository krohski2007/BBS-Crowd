package krohski.bbscrowd.client;

import krohski.bbscrowd.forms.FightForm;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.FightInput;
import krohski.bbscrowd.sim.Ground;
import mchorse.bbs_mod.forms.entities.StubEntity;
import mchorse.bbs_mod.forms.forms.ModelForm;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What is left of a battle: weapons in the ground, torn flags, fires and smoke. Always in the same places. */
public class Ruins
{
    private static final int SWORD = 0;
    private static final int SPEAR = 1;
    private static final int AXE = 2;
    private static final int SHIELD = 3;
    private static final int ARROW = 4;
    private static final int BANNER = 5;
    private static final int WRECK = 6;
    private static final int FIRE = 7;

    private record Relic(int kind, double x, double y, double z, float yaw, float tilt, float size, int side, long seed)
    {}

    private final List<Relic> relics = new ArrayList<>();
    private final Map<String, ModelForm> forms = new HashMap<>();
    private final StubEntity stub = new StubEntity();
    private long key;

    private static float random(long seed)
    {
        return (CrowdAgent.mix(seed) >>> 40) / (float) (1 << 24);
    }

    /** Once, until the fight is somewhere else. */
    private void prepare(FightInput input, Ground ground)
    {
        FightInput.Side a = input.sides[0];
        FightInput.Side b = input.sides[1];
        long key = input.seed * 31L + Double.hashCode(a.x + a.z * 3D) * 7L + Double.hashCode(b.x + b.z * 3D) * 13L + Double.hashCode(input.width);

        if (this.key == key && !this.relics.isEmpty()) return;

        this.key = key;
        this.relics.clear();

        double length = Math.max(1D, Math.hypot(b.x - a.x, b.z - a.z));
        double dirX = (b.x - a.x) / length;
        double dirZ = (b.z - a.z) / length;
        int count = (int) Math.max(16, Math.min(150, (length + 4D) * (input.width + 4D) * 0.14D));

        for (int i = 0; i < count; i++)
        {
            long seed = CrowdAgent.mix(input.seed * 977L + i * 7919L + 5L);
            float what = random(seed);
            int kind = what < 0.24F ? SWORD : what < 0.38F ? SPEAR : what < 0.46F ? AXE : what < 0.6F ? SHIELD : what < 0.86F ? ARROW : what < 0.925F ? BANNER : what < 0.955F ? WRECK : FIRE;

            /* The first ones, so that there is something of everything even when there is only little of it */
            if (i < 6) kind = new int[] {BANNER, SWORD, FIRE, SHIELD, WRECK, BANNER}[i];

            double along = (random(seed + 1L) * 1.16D - 0.08D) * length;
            double across = (random(seed + 2L) - 0.5D) * (input.width + 3D);
            double x = a.x + dirX * along - dirZ * across;
            double z = a.z + dirZ * along + dirX * across;
            double level = a.y + (b.y - a.y) * along / length;
            double y = ground.find(x, level, z);

            if (Double.isNaN(y)) continue;

            float tilt = (random(seed + 3L) - 0.5F) * 2F;

            this.relics.add(new Relic(kind, x, y, z, random(seed + 4L) * 360F, tilt, 0.9F + random(seed + 5L) * 0.2F, random(seed + 6L) < 0.5F ? 0 : 1, seed));
        }
    }

    private ModelForm get(String folder, String name, String texture)
    {
        return this.forms.computeIfAbsent(texture, (key) -> Weapons.create(folder, name, texture));
    }

    /** @param amount from 0 to 1: one after the other comes up */
    public void render(FightFormRenderer owner, StageFrame frame, FightForm form, FightInput input, Ground ground, float amount, Glow glow)
    {
        if (amount <= 0F || input == null || frame.picking) return;

        this.prepare(input, ground);
        this.stub.setWorld(frame.world);

        MatrixStack stack = frame.stack;
        List<Runnable> smoke = new ArrayList<>();
        float time = frame.getTime();

        for (int i = 0; i < this.relics.size(); i++)
        {
            Relic relic = this.relics.get(i);
            float there = Math.min(1F, amount * this.relics.size() - i);

            if (there <= 0F) break;

            frame.push(relic.x(), relic.y(), relic.z());

            if (frame.isVisible(5F))
            {
                String color = FightForm.COLORS[form.sides[relic.side()].color.get()];
                float size = relic.size() * (0.2F + 0.8F * there);
                int light = frame.getLight(relic.x(), relic.y() + 0.5D, relic.z());

                stack.push();
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(relic.yaw()));

                ModelForm model = null;

                switch (relic.kind())
                {
                    case SWORD, SPEAR, AXE ->
                    {
                        String name = relic.kind() == SWORD ? "sword" : relic.kind() == SPEAR ? "spear" : "axe";

                        model = this.get("weapons", name, name);

                        /* With the tip in the ground, or just lying there */
                        if (relic.seed() % 4L != 0L)
                        {
                            stack.translate(0F, relic.kind() == SPEAR ? 1.15F : relic.kind() == SWORD ? 0.78F : 0.95F, 0F);
                            stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(relic.tilt() * 15F));
                            stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees((relic.kind() == AXE ? 74F : 82F) + relic.tilt() * 12F));
                        }
                        else
                        {
                            stack.translate(0F, 0.07F, 0F);
                            stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90F));
                        }
                    }
                    case SHIELD ->
                    {
                        model = this.get("weapons", "shield", "shield_" + color);

                        /* Flat on the ground, or against something that isn't there any more */
                        stack.translate(0F, 0.1F, 0F);
                        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(86F + relic.tilt() * 9F));
                    }
                    case ARROW ->
                    {
                        model = this.get("weapons", "arrow", "arrow");
                        stack.translate(0F, 0.3F, 0F);
                        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(58F + relic.tilt() * 22F));
                    }
                    case BANNER ->
                    {
                        model = this.get("props", "banner", "banner_" + color);
                        stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(relic.tilt() * 17F));
                        stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(relic.tilt() * 9F));

                        /* In the wind */
                        model.pose.get().getOrCreate("cloth").rotate.z = (float) Math.toRadians(5F + Math.sin(time * 0.1F + relic.seed() % 20L) * 6F + Math.sin(time * 0.23F) * 2F);
                    }
                    case WRECK -> model = this.get("props", "wreck", "wreck");
                    default -> model = this.get("props", "embers", "embers");
                }

                stack.scale(size, size, size);

                if (relic.kind() == WRECK || relic.kind() == FIRE) frame.drawShadow(relic.x(), relic.y(), relic.z(), 0.8F, there);

                owner.renderOne(frame, model, this.stub, light, frame.context.overlay, frame.context.color);
                Batch.flush();
                stack.pop();

                if (!frame.shadowPass)
                {
                    if (relic.kind() == FIRE || relic.kind() == WRECK)
                    {
                        float fire = relic.kind() == FIRE ? 0.42F : 0.3F;

                        stack.push();
                        stack.translate(0F, 0.1F, 0F);
                        Flames.addFire(glow, time, relic.seed() & 1023L, fire, there);
                        stack.pop();
                        smoke.add(() ->
                        {
                            BufferBuilder builder = CrowdGuides.begin();

                            frame.push(relic.x(), relic.y() + 0.5D, relic.z());
                            Flames.addSmoke(builder, stack, time, relic.seed() & 1023L, 0.75F, 0x3a3734, there);
                            stack.pop();
                            CrowdGuides.end(builder, true);
                        });
                    }
                    else if (relic.seed() % 9L == 0L)
                    {
                        smoke.add(() ->
                        {
                            BufferBuilder builder = CrowdGuides.begin();

                            frame.push(relic.x(), relic.y() + 0.1D, relic.z());
                            Flames.addSmoke(builder, stack, time, relic.seed() & 1023L, 0.45F, 0x6b665f, there * 0.7F);
                            stack.pop();
                            CrowdGuides.end(builder, true);
                        });
                    }
                }
            }

            stack.pop();
        }

        Batch.flush();

        for (Runnable one : smoke) one.run();
    }
}
