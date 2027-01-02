package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import krohski.bbscrowd.sim.Fighter;
import krohski.bbscrowd.sim.Spell;
import krohski.bbscrowd.sim.Weapon;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.List;

/** What spells look like, and the dust that something huge stirs up. */
public class Magic
{
    private static final int[] COLORS = {0xffffff, 0xff7a24, 0x66ccff, 0xa9a4ff, 0x5dff84, 0x6ab4ff};

    private static final float BLAST = 26F;
    private static final float BOLT = 9F;
    private static final float HEAL = 34F;
    private static final float DUST = 24F;

    private interface Shape
    {
        public void draw(BufferBuilder builder, MatrixStack stack);
    }

    private final StageFrame frame;
    private final Glow glow;
    private final List<Shape> shapes = new ArrayList<>();

    public Magic(StageFrame frame, Glow glow)
    {
        this.frame = frame;
        this.glow = glow;
    }

    private static float random(long seed)
    {
        return (CrowdAgent.mix(seed) >>> 40) / (float) (1 << 24);
    }

    private static float clamp(float value)
    {
        return Math.max(0F, Math.min(1F, value));
    }

    private void at(double x, double y, double z, Runnable draw)
    {
        this.frame.push(x, y, z);
        draw.run();
        this.frame.stack.pop();
    }

    private void box(double x, double y, double z, float half, float turn, int color, float alpha)
    {
        this.shapes.add((builder, stack) ->
        {
            this.frame.push(x, y, z);
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(turn));
            stack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(turn * 0.7F));
            CrowdGuides.box(builder, stack, -half, -half, -half, half, half, half, color, alpha);
            stack.pop();
        });
    }

    /** Everything one of them has to do with, wherever that is. */
    public void add(Fighter fighter, double x, double y, double z, float yaw)
    {
        float time = this.frame.getTime();

        if (fighter.boss)
        {
            this.addDust(fighter, time);

            return;
        }

        if (fighter.mode == CrowdMode.FROZEN) this.addIce(fighter, x, y, z, time - fighter.modeStart);
        else if (fighter.frozenAt > 0) this.addShards(fighter, x, y, z, time);

        if (fighter.weapon != Weapon.STAFF || fighter.spell == Spell.NONE) return;

        long seed = fighter.shotTick * 7919L + fighter.index * 31L + fighter.side * 17L;
        int color = COLORS[fighter.spell];

        if (fighter.mode == CrowdMode.SHOOT) this.addCircle(x, y, z, yaw, time - fighter.modeStart, color, seed);
        if (fighter.domeUntil > fighter.domeFrom) this.addDome(fighter, time);

        float since = time - fighter.shotTick;

        if (since < 0F || fighter.spell == Spell.SHIELD) return;

        switch (fighter.spell)
        {
            case Spell.FIRE -> this.addFireball(fighter, since, seed);
            case Spell.ICE -> this.addIcicle(fighter, since, seed);
            case Spell.LIGHTNING -> this.addLightning(fighter, since, seed);
            case Spell.HEAL -> this.addHealing(fighter, since, seed);
        }
    }

    /** Signs on the ground, and light that gathers at the tip of the staff. */
    private void addCircle(double x, double y, double z, float yaw, float since, int color, long seed)
    {
        float strength = clamp(since / 7F) * clamp((Spell.LENGTH - since) / 9F);

        if (strength <= 0F) return;

        this.at(x, y + 0.04D, z, () ->
        {
            float turn = since * 3.4F;

            this.glow.addRing(1.15F, 0.05F, 0F, 0F, color, 0.95F * strength);
            this.glow.addRing(0.86F, 0.03F, 0F, 0F, color, 0.8F * strength);
            this.glow.addPool(0F, 0F, 0F, 1.5F, 1.5F, color, 0.2F * strength);

            /* Two triangles make a star */
            for (int i = 0; i < 6; i++)
            {
                double a = Math.toRadians(turn + i * 60F);
                double b = Math.toRadians(turn + i * 60F + 120F);

                this.glow.addLine((float) Math.cos(a) * 0.86F, 0F, (float) Math.sin(a) * 0.86F, (float) Math.cos(b) * 0.86F, 0F, (float) Math.sin(b) * 0.86F, 0.035F, color, 0.7F * strength);
            }

            for (int i = 0; i < 10; i++)
            {
                double a = Math.toRadians(-turn * 1.4F + i * 36F);

                this.glow.addLine((float) Math.cos(a) * 0.92F, 0F, (float) Math.sin(a) * 0.92F, (float) Math.cos(a) * 1.09F, 0F, (float) Math.sin(a) * 1.09F, 0.04F, color, 0.9F * strength);
            }
        });

        if (since > Spell.RELEASE + 0.5F) return;

        float gathered = clamp(since / Spell.RELEASE);
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        double tipX = x - cos * 0.42D - sin * 0.05D;
        double tipY = y + 2.55D;
        double tipZ = z - sin * 0.42D + cos * 0.05D;

        this.at(tipX, tipY, tipZ, () ->
        {
            this.glow.addHalo(0F, 0F, 0F, 0.2F + gathered * 0.45F, color, 0.9F * gathered);
            this.glow.addHalo(0F, 0F, 0F, 0.1F + gathered * 0.15F, 0xffffff, 0.9F * gathered);

            for (int i = 0; i < 9; i++)
            {
                float life = (since / 9F + random(seed + i * 13L)) % 1F;
                float far = (1F - life) * 1.1F;
                float a = random(seed + i * 29L) * 6.283F + life * 2.5F;
                float up = (random(seed + i * 41L) - 0.6F) * far * 1.4F;

                this.glow.addHalo((float) Math.cos(a) * far, up, (float) Math.sin(a) * far, 0.05F + life * 0.03F, color, life * gathered);
            }
        });
    }

    private void addFireball(Fighter fighter, float since, long seed)
    {
        float flight = fighter.shotFlight;

        if (since < flight)
        {
            for (int i = 0; i < 9; i++)
            {
                float at = (since - i * 0.55F) / flight;

                if (at < 0F) break;

                double[] place = this.follow(fighter, at, 0.1D);
                float size = 0.62F - i * 0.05F;
                float wobble = i * 0.035F;
                int step = i;

                this.at(place[0] + (random(seed + i + (long) since * 7L) - 0.5F) * wobble, place[1] + (random(seed + i * 3L + (long) since * 11L) - 0.5F) * wobble, place[2], () ->
                {
                    this.glow.addHalo(0F, 0F, 0F, size, step < 2 ? 0xffa640 : step < 5 ? 0xff6a1c : 0xc8340c, 0.75F - step * 0.07F);

                    if (step == 0) this.glow.addHalo(0F, 0F, 0F, 0.27F, 0xffffff, 1F);
                });
            }

            double[] place = this.follow(fighter, since / flight, 0.1D);

            /* Light alone can't be seen in front of a bright sky */
            for (int i = 8; i >= 1; i--)
            {
                float at = (since - i * 0.7F) / flight;

                if (at < 0F) continue;

                double[] last = this.follow(fighter, at, 0.1D);

                this.box(last[0] + (random(seed + i * 3L) - 0.5F) * 0.05D * i, last[1] + (random(seed + i * 5L) - 0.5F) * 0.05D * i, last[2] + (random(seed + i * 7L) - 0.5F) * 0.05D * i, 0.24F - i * 0.018F, since * 30F + i * 50F, i < 3 ? 0xff9a2c : i < 6 ? 0xe2501a : 0x4a3a34, 0.62F - i * 0.055F);
            }

            this.box(place[0], place[1], place[2], 0.3F, since * 26F, 0xff6a1e, 0.55F);
            this.box(place[0], place[1], place[2], 0.22F, since * 34F + 30F, 0xffa832, 0.85F);
            this.box(place[0], place[1], place[2], 0.13F, since * 40F, 0xfff4cc, 1F);

            return;
        }

        this.addBlast(fighter.shotX, fighter.shotY - 0.4D, fighter.shotZ, since - flight, seed, fighter.shotHits ? 1F : 0.5F);
    }

    /** @param arc how much higher it goes in the middle, for each block it flies */
    private double[] follow(Fighter fighter, float at, double arc)
    {
        double dx = fighter.shotX - fighter.shotFromX;
        double dy = fighter.shotY - fighter.shotFromY;
        double dz = fighter.shotZ - fighter.shotFromZ;

        return new double[] {fighter.shotFromX + dx * at, fighter.shotFromY + dy * at + Math.hypot(dx, dz) * arc * 4D * at * (1D - at), fighter.shotFromZ + dz * at};
    }

    private void addBlast(double x, double y, double z, float since, long seed, float size)
    {
        if (since > BLAST) return;

        float flash = clamp(1F - since / 7F);
        float out = 1F - (float) Math.pow(1F - clamp(since / 12F), 3D);

        this.at(x, y, z, () ->
        {
            this.glow.addHalo(0F, 0.5F, 0F, (0.9F + out * 2.3F) * size, 0xff8a2c, 0.95F * flash);
            this.glow.addHalo(0F, 0.4F, 0F, (0.5F + out * 0.9F) * size, 0xfff2c4, flash);
            this.glow.addPool(0F, 0.05F, 0F, 4.6F * size, 4.6F * size, 0xff7a20, 0.75F * clamp(1F - since / 16F));
            this.glow.addRing((float) Spell.BLAST * 1.25F * out * size, 0.3F, 0F, 0.12F, 0xff9a40, 0.8F * clamp(1F - since / 11F));

            for (int i = 0; i < 26; i++)
            {
                float a = random(seed + i * 17L) * 6.283F;
                float speed = (0.5F + random(seed + i * 23L)) * 2.5F * size;
                float up = (0.5F + random(seed + i * 37L) * 1.3F) * 2.4F * size;
                float t = since / 20F;
                float fade = clamp(1F - t);

                if (fade <= 0F) break;

                float ease = 1F - (1F - Math.min(1F, t)) * (1F - Math.min(1F, t));

                this.glow.addHalo((float) Math.cos(a) * speed * ease, Math.max(0.04F, up * ease - 2.6F * t * t * size), (float) Math.sin(a) * speed * ease, i % 3 == 0 ? 0.17F * fade : 0.09F, i % 2 == 0 ? 0xffc257 : 0xff6420, fade);
            }

            for (int i = 0; i < 9; i++)
            {
                float t = since / 13F;
                float fade = clamp(1F - t) * clamp(since);
                float a = random(seed + i * 71L) * 6.283F;
                float r = (0.3F + random(seed + i * 73L) * 1.1F) * out * size;

                this.glow.addHalo((float) Math.cos(a) * r, 0.25F + t * 1.3F * random(seed + i * 79L), (float) Math.sin(a) * r, (0.85F - t * 0.4F) * size, i % 2 == 0 ? 0xff7a1e : 0xe2420f, 0.6F * fade);
            }
        });

        for (int i = 0; i < 12; i++)
        {
            float a = random(seed + i * 101L) * 6.283F;
            float t = since / BLAST;
            float r = (0.35F + random(seed + i * 103L) * 1.4F) * (0.5F + out * 0.7F) * size;
            float half = (0.2F + random(seed + i * 107L) * 0.2F) * (0.6F + t) * size;

            this.box(x + Math.cos(a) * r, y + 0.25D + t * (1F + random(seed + i * 109L) * 1.4F), z + Math.sin(a) * r, half, i * 31F + since * 3F, i % 3 == 0 ? 0x4a4038 : 0x2e2926, 0.42F * clamp(since / 3F) * (1F - t));
        }
    }

    private void addIcicle(Fighter fighter, float since, long seed)
    {
        float flight = fighter.shotFlight;

        if (since < flight)
        {
            double[] place = this.follow(fighter, since / flight, 0.03D);
            double dx = fighter.shotX - fighter.shotFromX;
            double dz = fighter.shotZ - fighter.shotFromZ;

            this.shapes.add((builder, stack) ->
            {
                this.frame.push(place[0], place[1], place[2]);
                stack.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(dx, dz)));
                stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(since * 34F));
                CrowdGuides.box(builder, stack, -0.1F, -0.1F, -0.5F, 0.1F, 0.1F, 0.3F, 0xbdeeff, 0.95F);
                CrowdGuides.box(builder, stack, -0.055F, -0.055F, 0.3F, 0.055F, 0.055F, 0.62F, 0xf2fdff, 1F);
                CrowdGuides.box(builder, stack, -0.17F, -0.04F, -0.45F, 0.17F, 0.04F, -0.05F, 0x86d8f8, 0.9F);
                stack.pop();
            });
            this.at(place[0], place[1], place[2], () -> this.glow.addHalo(0F, 0F, 0F, 0.6F, 0x58bcff, 0.6F));

            for (int i = 1; i < 9; i++)
            {
                float at = (since - i * 0.6F) / flight;

                if (at < 0F) break;

                double[] last = this.follow(fighter, at, 0.03D);
                int step = i;

                this.at(last[0] + (random(seed + i * 7L) - 0.5F) * 0.3F, last[1] + (random(seed + i * 11L) - 0.5F) * 0.3F, last[2] + (random(seed + i * 19L) - 0.5F) * 0.3F, () -> this.glow.addHalo(0F, 0F, 0F, 0.12F - step * 0.008F, 0xa8e8ff, 0.9F - step * 0.09F));
            }

            return;
        }

        float after = since - flight;

        if (after > 18F) return;

        float out = 1F - (float) Math.pow(1F - clamp(after / 9F), 2D);
        float fade = clamp(1F - after / 18F);

        this.at(fighter.shotX, fighter.shotY - 1.1D, fighter.shotZ, () ->
        {
            this.glow.addRing(2F * out, 0.22F, 0F, 0.06F, 0x8fdcff, 0.8F * fade);
            this.glow.addPool(0F, 0.05F, 0F, 2.6F, 2.6F, 0x58b8ff, 0.5F * fade);
            this.glow.addHalo(0F, 1F, 0F, 1.5F, 0x8fdcff, 0.6F * clamp(1F - after / 7F));

            for (int i = 0; i < 16; i++)
            {
                float a = random(seed + i * 43L) * 6.283F;
                float r = (0.3F + random(seed + i * 47L) * 1.6F) * out;

                this.glow.addHalo((float) Math.cos(a) * r, 0.2F + random(seed + i * 53L) * 1.7F * (1F - after / 26F), (float) Math.sin(a) * r, 0.05F, 0xd8f6ff, fade);
            }
        });
    }

    /** A block of ice, for as long as they are in there. */
    private void addIce(Fighter fighter, double x, double y, double z, float since)
    {
        float grown = clamp(since / 4F);
        long seed = fighter.index * 31L + fighter.side;

        this.shapes.add((builder, stack) ->
        {
            this.frame.push(x, y, z);
            stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-fighter.yaw));
            CrowdGuides.box(builder, stack, -0.52F, 0F, -0.48F, 0.52F, 1.98F * grown, 0.52F, 0x9fe2ff, 0.38F);
            CrowdGuides.box(builder, stack, -0.44F, 0.02F, -0.56F, 0.4F, 1.5F * grown, 0.6F, 0xc8f2ff, 0.26F);

            for (int i = 0; i < 8; i++)
            {
                float a = i * 0.785F + random(seed + i) * 0.5F;
                float high = (0.35F + random(seed + i * 5L) * 0.75F) * grown;

                stack.push();
                stack.translate(Math.cos(a) * 0.55F, 0F, Math.sin(a) * 0.55F);
                stack.multiply(RotationAxis.POSITIVE_Y.rotation(-a));
                stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-24F));
                CrowdGuides.box(builder, stack, -0.1F, 0F, -0.1F, 0.1F, high, 0.1F, 0xbdeeff, 0.72F);
                CrowdGuides.box(builder, stack, -0.05F, high, -0.05F, 0.05F, high + 0.16F * grown, 0.05F, 0xeefcff, 0.85F);
                stack.pop();
            }

            stack.pop();
        });
        this.at(x, y, z, () ->
        {
            this.glow.addPool(0F, 0.03F, 0F, 1.4F, 1.4F, 0x4aa8ff, 0.28F * grown);
            this.glow.addHalo(0F, 1F, 0F, 1.3F, 0x4aa8ff, 0.16F * grown);
        });
    }

    /** And then it's in pieces. */
    private void addShards(Fighter fighter, double x, double y, double z, float time)
    {
        float since = time - fighter.frozenAt - Spell.FROZEN;

        if (since < 0F || since > 16F) return;

        long seed = fighter.frozenAt * 31L + fighter.index;

        for (int i = 0; i < 18; i++)
        {
            float a = random(seed + i * 3L) * 6.283F;
            float t = since / 16F;
            float out = (0.35F + random(seed + i * 5L) * 1.3F) * (1F - (1F - t) * (1F - t));
            float up = Math.max(0.05F, random(seed + i * 7L) * 1.7F + t * 0.8F - t * t * 2.6F);

            this.box(x + Math.cos(a) * (0.3F + out), y + up, z + Math.sin(a) * (0.3F + out), 0.05F + random(seed + i * 11L) * 0.07F, i * 40F + since * 20F, i % 2 == 0 ? 0xbdeeff : 0xeefcff, 0.9F * (1F - t));
        }
    }

    /** Out of the sky, and from one to the next. */
    private void addLightning(Fighter fighter, float since, long seed)
    {
        if (since > 20F) return;

        double x = fighter.shotX, y = fighter.shotY - 1.1D, z = fighter.shotZ;
        float strength = since < BOLT ? 1F - since / BOLT * 0.6F : 0F;
        /* It flickers */
        long beat = (long) Math.floor(since / 1.5F);
        boolean there = since < BOLT && (beat == 0 || random(seed + beat * 7L) > 0.25F);

        this.at(x, y, z, () ->
        {
            float flash = clamp(1F - since / 6F);

            this.glow.addHalo(0F, 0.8F, 0F, 3.2F, 0x8f88ff, 0.8F * flash);
            this.glow.addPool(0F, 0.05F, 0F, 4.4F, 4.4F, 0x9a94ff, 0.75F * clamp(1F - since / 10F));
            this.glow.addRing(2.2F * (1F - (1F - clamp(since / 8F)) * (1F - clamp(since / 8F))), 0.14F, 0F, 0.07F, 0xc8c4ff, clamp(1F - since / 9F));

            for (int i = 0; i < 14; i++)
            {
                float t = since / 15F;
                float a = random(seed + i * 61L) * 6.283F;
                float out = (0.5F + random(seed + i * 67L) * 1.7F) * (1F - (1F - Math.min(1F, t)) * (1F - Math.min(1F, t)));

                if (t < 1F) this.glow.addHalo((float) Math.cos(a) * out, Math.max(0.04F, 0.2F + random(seed + i * 71L) * 1.3F * t * 2F - t * t * 2.2F), (float) Math.sin(a) * out, 0.06F, 0xd8d4ff, 1F - t);
            }
        });

        if (!there) return;

        this.addBolt(x + (random(seed + beat) - 0.5F) * 3F, y + 17D, z + (random(seed + beat * 3L) - 0.5F) * 3F, x, y + 0.1D, z, seed + beat * 977L, 15, 0.55F, 0.11F, strength, true);

        /* The staff is what called it */
        this.addBolt(fighter.shotFromX, fighter.shotFromY + 0.9D, fighter.shotFromZ, x, y + 1.1D, z, seed + beat * 571L, 8, 0.3F, 0.045F, strength * 0.7F, false);

        if (fighter.chained > 0) this.addBolt(x, y + 1.1D, z, fighter.chainX, fighter.chainY, fighter.chainZ, seed + beat * 331L, 6, 0.3F, 0.07F, strength, false);
        if (fighter.chained > 1) this.addBolt(fighter.chainX, fighter.chainY, fighter.chainZ, fighter.chain2X, fighter.chain2Y, fighter.chain2Z, seed + beat * 131L, 6, 0.3F, 0.06F, strength, false);
    }

    private void addBolt(double x1, double y1, double z1, double x2, double y2, double z2, long seed, int parts, float wild, float width, float strength, boolean branches)
    {
        double[] last = {x1, y1, z1};

        for (int i = 1; i <= parts; i++)
        {
            double at = i / (double) parts;
            double off = i == parts ? 0D : wild * 2D;
            double[] next = {
                x1 + (x2 - x1) * at + (random(seed + i * 3L) - 0.5D) * off,
                y1 + (y2 - y1) * at + (random(seed + i * 5L) - 0.5D) * off * 0.6D,
                z1 + (z2 - z1) * at + (random(seed + i * 7L) - 0.5D) * off
            };
            double[] from = last;

            this.at(from[0], from[1], from[2], () ->
            {
                float dx = (float) (next[0] - from[0]), dy = (float) (next[1] - from[1]), dz = (float) (next[2] - from[2]);

                this.glow.addLine(0F, 0F, 0F, dx, dy, dz, width * 3.4F, 0x6a5cff, 0.5F * strength);
                this.glow.addLine(0F, 0F, 0F, dx, dy, dz, width, 0xf4f2ff, strength);
            });

            if (branches && random(seed + i * 11L) < 0.3F)
            {
                this.addBolt(next[0], next[1], next[2], next[0] + (random(seed + i * 13L) - 0.5D) * 5D, next[1] - 1.5D - random(seed + i * 17L) * 2.5D, next[2] + (random(seed + i * 19L) - 0.5D) * 5D, seed + i * 4099L, 4, wild * 0.7F, width * 0.45F, strength * 0.75F, false);
            }

            last = next;
        }
    }

    private void addHealing(Fighter fighter, float since, long seed)
    {
        if (!fighter.shotHits || since > HEAL) return;

        float strength = clamp(since / 5F) * clamp((HEAL - since) / 12F);

        this.at(fighter.shotX, fighter.shotY + 0.05D, fighter.shotZ, () ->
        {
            this.glow.addRing(1.05F, 0.06F, 0F, 0F, 0x8dffae, 0.9F * strength);
            this.glow.addPool(0F, 0F, 0F, 1.9F, 1.9F, 0x4dff7a, 0.5F * strength);
            this.glow.addColumn(0.95F, 2.8F, 0x59ff88, 0.26F * strength);

            for (int i = 0; i < 18; i++)
            {
                float life = (since / 20F + random(seed + i * 3L)) % 1F;
                float a = random(seed + i * 5L) * 6.283F + since * 0.06F;
                float r = 0.35F + random(seed + i * 7L) * 0.65F;
                float px = (float) Math.cos(a) * r, pz = (float) Math.sin(a) * r, py = life * 2.5F;
                float alpha = strength * (1F - life);

                if (i % 3 == 0)
                {
                    /* A little cross */
                    this.glow.addLine(px, py - 0.1F, pz, px, py + 0.1F, pz, 0.05F, 0xd8ffe2, alpha);
                    this.glow.addLine(px - 0.1F, py, pz, px + 0.1F, py, pz, 0.05F, 0xd8ffe2, alpha);
                }
                else this.glow.addHalo(px, py, pz, 0.07F, 0x9dffb6, alpha);
            }
        });
    }

    private void addDome(Fighter fighter, float time)
    {
        float since = time - fighter.domeFrom;
        float left = fighter.domeUntil - time;

        if (since < 0F || left < 0F) return;

        float grown = 1F - (float) Math.pow(1F - clamp(since / 9F), 3D);
        float strength = clamp(left / 12F) * (0.85F + 0.15F * (float) Math.sin(time * 0.16F));
        float hit = time - fighter.domeHit;

        this.at(fighter.domeX, fighter.domeY, fighter.domeZ, () ->
        {
            this.glow.addDome((float) Spell.DOME * grown, time, 0x4a9cff, strength);
            this.glow.addRing((float) Spell.DOME * grown, 0.1F, 0F, 0.05F, 0x8cc4ff, 0.8F * strength);
        });

        if (hit < 0F || hit > 12F) return;

        this.at(fighter.domeHitX, fighter.domeHitY, fighter.domeHitZ, () ->
        {
            this.glow.addHalo(0F, 0F, 0F, 0.4F + hit * 0.12F, 0xbfe0ff, 0.95F * (1F - hit / 12F));
            this.glow.addHalo(0F, 0F, 0F, 0.25F, 0xffffff, clamp(1F - hit / 4F));
        });
    }

    /** Where a club or something heavier comes down. */
    private void addDust(Fighter fighter, float time)
    {
        float since = time - fighter.shotTick;
        long seed = fighter.shotTick * 131L + fighter.index;

        if (since >= 0F && since < DUST && fighter.shotFlight == 0) this.addCloud(fighter.shotX, fighter.shotY, fighter.shotZ, since, seed, 2.6F, 34);

        if (fighter.down)
        {
            float fallen = time - fighter.downAt - 34F;
            double yaw = Math.toRadians(fighter.yaw);

            if (fallen >= 0F && fallen < DUST) this.addCloud(fighter.x - Math.sin(yaw) * 2D, fighter.y, fighter.z + Math.cos(yaw) * 2D, fallen, seed + 5L, 4F, 46);
        }
    }

    /** Dust and dirt, in a ring that gets wider. */
    public void addCloud(double x, double y, double z, float since, long seed, float size, int count)
    {
        float t = since / DUST;
        float out = 1F - (1F - t) * (1F - t) * (1F - t);

        for (int i = 0; i < count; i++)
        {
            float a = i * 6.283F / count + random(seed + i) * 0.5F;
            boolean dirt = i % 3 == 0;
            float r = size * (0.25F + out * (0.6F + random(seed + i * 3L) * 0.6F)) * (dirt ? 0.8F : 1F);
            float up = dirt ? Math.max(0.05F, (1F + random(seed + i * 5L) * 2F) * t * 2.2F - t * t * 6.5F) : (0.1F + random(seed + i * 5L) * 0.55F) * (0.4F + t);
            float half = dirt ? 0.05F + random(seed + i * 7L) * 0.09F : (0.13F + random(seed + i * 7L) * 0.2F) * (0.7F + t);

            this.box(x + Math.cos(a) * r, y + up, z + Math.sin(a) * r, half, i * 37F + (dirt ? since * 17F : since * 2F), dirt ? 0x6a5138 : 0xa8987e, (dirt ? 0.95F : 0.5F) * (1F - t));
        }

        if (since > 7F) return;

        this.at(x, y + 0.05D, z, () -> this.glow.addRing(size * 1.1F * (1F - (1F - since / 7F) * (1F - since / 7F)), 0.2F, 0F, 0F, 0xd8c8a8, 0.4F * (1F - since / 7F)));
    }

    /** What a horse leaves behind. */
    public void addHooves(double x, double y, double z, float yaw, double around, double speed, long seed)
    {
        if (speed < 0.16D) return;

        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        float time = this.frame.getTime();

        for (int i = 0; i < 9; i++)
        {
            float life = (float) ((time / 11F + i / 9F) % 1F);
            long turn = (long) Math.floor(time / 11F + i / 9F);
            long key = seed * 31L + i * 17L + turn * 101L;
            double back = 0.9D + life * 11D * speed;
            double side = (random(key) - 0.5D) * 0.9D;

            this.box(x + sin * back - cos * side, y + 0.08D + life * (0.15D + random(key + 1L) * 0.4D), z - cos * back - sin * side, (0.06F + random(key + 2L) * 0.07F) * (0.7F + life), i * 40F, 0xa08c6c, 0.5F * (1F - life) * clamp((float) (speed - 0.16D) * 9F));
        }
    }

    /** A mug or a bottle that didn't survive. */
    public void addPieces(Fighter fighter)
    {
        float since = this.frame.getTime() - fighter.shotTick - fighter.shotFlight;

        if (fighter.tossed == 0 || since < 0F || since > 20F) return;

        long seed = fighter.shotTick * 53L + fighter.index;
        float t = since / 20F;
        int color = fighter.tossed == 1 ? 0x4f9a5e : 0x7f5a34;

        for (int i = 0; i < 14; i++)
        {
            float a = random(seed + i) * 6.283F;
            float out = (0.25F + random(seed + i * 3L) * 0.95F) * (1F - (1F - t) * (1F - t));
            double down = Math.max(fighter.y + 0.03D, fighter.shotY + random(seed + i * 5L) * 0.9D * t * 2D - t * t * 3.2D);
            boolean drink = fighter.tossed != 3 && i % 3 == 0;

            this.box(fighter.shotX + Math.cos(a) * out, down, fighter.shotZ + Math.sin(a) * out, drink ? 0.03F : fighter.tossed == 3 ? 0.05F + random(seed + i * 7L) * 0.06F : 0.035F, i * 50F + since * 25F, drink ? 0xe8c45a : color, 1F - t * t);
        }
    }

    /** After everything solid. */
    public void draw()
    {
        if (!this.shapes.isEmpty())
        {
            Batch.flush();

            BufferBuilder builder = CrowdGuides.begin();

            for (Shape shape : this.shapes) shape.draw(builder, this.frame.stack);

            CrowdGuides.end(builder, true);
        }

        this.glow.draw();
    }
}
