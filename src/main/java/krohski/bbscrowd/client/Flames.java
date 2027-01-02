package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;

/** Fire and smoke, made of light and little boxes. Only the time decides what they look like. */
public class Flames
{
    private static float random(long seed)
    {
        return (CrowdAgent.mix(seed) >>> 40) / (float) (1 << 24);
    }

    /**
     * Where the stack is at.
     *
     * @param size how wide it is, in blocks
     * @param strength from 0 to 1
     */
    public static void addFire(Glow glow, float time, long seed, float size, float strength)
    {
        if (strength <= 0.01F) return;

        float flicker = 0.85F + 0.1F * (float) Math.sin(time * 0.9F + seed) + 0.05F * (float) Math.sin(time * 2.3F);
        int count = 9 + Math.round(size * 9F);

        glow.addPool(0F, 0.03F, 0F, size * 4.2F, size * 4.2F, 0xff8a30, 0.3F * strength * flicker);
        glow.addHalo(0F, size * 0.7F, 0F, size * 2.6F, 0xff7a20, 0.16F * strength * flicker);
        glow.addHalo(0F, size * 0.4F, 0F, size * 0.9F, 0xffb040, 0.55F * strength * flicker);

        for (int i = 0; i < count; i++)
        {
            float life = 11F + random(seed * 31L + i) * 9F;
            float at = (time + random(seed * 17L + i) * life) / life;
            long turn = (long) Math.floor(at);
            float age = at - turn;
            long key = seed * 131L + i * 7919L + turn * 104729L;
            float angle = random(key) * 6.283F;
            float out = (float) Math.sqrt(random(key + 1)) * size * 0.55F * (1F - age * 0.75F);
            float up = age * size * (1.5F + random(key + 2) * 0.9F);
            float fade = Math.min(1F, age * 5F) * (1F - age);
            int color = age < 0.3F ? 0xffd070 : age < 0.6F ? 0xff8a28 : 0xe04014;

            glow.addHalo((float) Math.cos(angle) * out + (float) Math.sin(time * 0.35F + i) * 0.05F * size * age, up, (float) Math.sin(angle) * out, size * (0.42F - age * 0.26F), color, 0.75F * fade * strength);
        }

        for (int i = 0; i < 4; i++)
        {
            float at = time / (26F + i * 5F) + random(seed + i * 77L);
            long turn = (long) Math.floor(at);
            float age = at - turn;
            long key = seed * 977L + i * 31L + turn * 7L;
            float angle = random(key) * 6.283F + age * 2F;

            glow.addHalo((float) Math.cos(angle) * size * (0.25F + age * 0.5F), size * (0.6F + age * 2.6F), (float) Math.sin(angle) * size * (0.25F + age * 0.5F), 0.035F, 0xffa040, (1F - age) * strength);
        }
    }

    /** Goes up, and with the wind. */
    public static void addSmoke(BufferBuilder builder, MatrixStack stack, float time, long seed, float size, int color, float strength)
    {
        int count = 12;

        for (int i = 0; i < count; i++)
        {
            float life = 90F;
            float at = (time + i * life / count + random(seed + i) * 6F) / life;
            long turn = (long) Math.floor(at);
            float age = at - turn;
            long key = seed * 211L + i * 733L + turn * 9176L;
            float up = age * size * 7F;
            float x = (random(key) - 0.5F) * size * (0.5F + age) + age * age * size * 2.4F;
            float z = (random(key + 1) - 0.5F) * size * (0.5F + age) + age * size * 0.6F;
            float half = size * (0.16F + age * 0.4F) * (0.8F + random(key + 2) * 0.4F);
            float alpha = Math.min(1F, age * 6F) * (1F - age) * 0.34F * strength;

            CrowdGuides.box(builder, stack, x - half, up - half, z - half, x + half, up + half, z + half, color, alpha);
        }
    }
}
