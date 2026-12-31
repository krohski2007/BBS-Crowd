package krohski.bbscrowd.client;

import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.Fighter;
import krohski.bbscrowd.sim.Weapon;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.List;

/** Bullets, arrows, flashes and sparks: all that flies through the air in a fight. */
public class FightEffects
{
    private static final float BULLET = 1.6F;
    private static final float PUFF = 7F;
    private static final float SPARKS = 5F;
    /** How long arrows stick in the ground, in ticks */
    private static final float STUCK = 80F;

    private interface Shape
    {
        public void draw(BufferBuilder builder, MatrixStack stack);
    }

    private final StageFrame frame;
    private final List<Shape> shapes = new ArrayList<>();

    public FightEffects(StageFrame frame)
    {
        this.frame = frame;
    }

    /** Somewhere between two numbers, and always the same for the same shot. */
    private static float random(Fighter fighter, int index)
    {
        return (CrowdAgent.mix(fighter.shotTick * 7919L + fighter.index * 31L + fighter.side * 17L + index * 104729L) >>> 40) / (float) (1 << 24);
    }

    /** Where bullets leave the weapon, going by the animation of it. */
    private static double[] getMuzzle(Fighter fighter, double x, double y, double z, float yaw, float scale)
    {
        double right = (fighter.weapon == Weapon.RIFLE ? 0.29D : 0.1D) * scale;
        double up = (fighter.weapon == Weapon.RIFLE ? 1.4D : 1.52D) * scale;
        double ahead = (fighter.weapon == Weapon.RIFLE ? 1.6D : 0.98D) * scale;
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));

        return new double[] {x - sin * ahead - cos * right, y + up, z + cos * ahead - sin * right};
    }

    public void addShot(Fighter fighter, double x, double y, double z, float yaw, float scale)
    {
        if (fighter.weapon != Weapon.PISTOL && fighter.weapon != Weapon.RIFLE) return;

        float time = this.frame.getTime() - fighter.shotTick;

        if (time < 0F || time > PUFF) return;

        double[] from = getMuzzle(fighter, x, y, z, yaw, scale);

        if (time < 1.4F)
        {
            float size = (0.16F + 0.1F * random(fighter, 1)) * (1F - time / 2.8F);
            float turn = random(fighter, 2) * 90F;

            this.shapes.add((builder, stack) ->
            {
                this.frame.push(from[0], from[1], from[2]);
                stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
                stack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(turn));
                CrowdGuides.box(builder, stack, -size * 0.4F, -size * 0.4F, 0F, size * 0.4F, size * 0.4F, size * 2.6F, 0xfff6cf, 0.95F);
                CrowdGuides.box(builder, stack, -size, -size * 0.22F, 0F, size, size * 0.22F, size, 0xffc34a, 0.85F);
                CrowdGuides.box(builder, stack, -size * 0.22F, -size, 0F, size * 0.22F, size, size, 0xffc34a, 0.85F);
                stack.pop();
            });
        }

        double dx = fighter.shotX - from[0];
        double dy = fighter.shotY - from[1];
        double dz = fighter.shotZ - from[2];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < 0.5D) return;

        if (time < BULLET)
        {
            float start = Math.max(0F, (time - 0.5F) / (BULLET - 0.5F));
            float end = Math.min(1F, time / (BULLET - 0.5F));

            this.shapes.add((builder, stack) ->
            {
                this.frame.push(from[0], from[1], from[2]);
                stack.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(dx, dz)));
                stack.multiply(RotationAxis.POSITIVE_X.rotation((float) -Math.atan2(dy, Math.hypot(dx, dz))));
                CrowdGuides.box(builder, stack, -0.012F, -0.012F, (float) length * start, 0.012F, 0.012F, (float) length * end, 0xffe9a0, 0.9F);
                stack.pop();
            });
        }

        if (time >= 1F && !fighter.shotHits)
        {
            this.addPuff(fighter, (time - 1F) / (PUFF - 1F), 0xb9b0a0);
        }
    }

    /** Dust where a bullet went in. */
    private void addPuff(Fighter fighter, float progress, int color)
    {
        this.shapes.add((builder, stack) ->
        {
            for (int i = 0; i < 5; i++)
            {
                float angle = random(fighter, i * 3 + 10) * 6.283F;
                float out = progress * (0.15F + random(fighter, i * 3 + 11) * 0.35F);
                float up = progress * (0.2F + random(fighter, i * 3 + 12) * 0.5F) - progress * progress * 0.3F;
                float size = 0.05F * (1F - progress * 0.6F);

                this.frame.push(fighter.shotX + Math.cos(angle) * out, fighter.shotY + up, fighter.shotZ + Math.sin(angle) * out);
                CrowdGuides.box(builder, stack, -size, -size, -size, size, size, size, color, 0.8F * (1F - progress));
                stack.pop();
            }
        });
    }

    /** Sparks where weapons meet. */
    public void addHit(Fighter fighter, double x, double y, double z, float yaw)
    {
        float time = this.frame.getTime() - fighter.hitTick;

        if (fighter.hitKind != Fighter.HIT_BLOCKED || fighter.weapon == Weapon.FISTS || time < 0F || time >= SPARKS) return;

        float progress = time / SPARKS;
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));

        this.shapes.add((builder, stack) ->
        {
            for (int i = 0; i < 7; i++)
            {
                long seed = CrowdAgent.mix(fighter.hitTick * 31L + fighter.index * 131L + i * 7L);
                float across = ((seed & 255) / 255F - 0.5F) * 1.2F * progress;
                float up = ((seed >> 8 & 255) / 255F - 0.2F) * 0.9F * progress - progress * progress * 0.6F;
                float ahead = 0.55F + ((seed >> 16 & 255) / 255F - 0.5F) * 0.5F * progress;
                float size = 0.022F * (1.2F - progress);

                this.frame.push(x - sin * ahead - cos * across, y + 1.35D + up, z + cos * ahead - sin * across);
                CrowdGuides.box(builder, stack, -size, -size, -size, size, size, size, i % 2 == 0 ? 0xfff0b0 : 0xffb347, 1F);
                stack.pop();
            }
        });
    }

    /** Puts the stack to where an arrow is; returns whether there is one, and only then the stack has to be popped. */
    public boolean pushArrow(Fighter fighter)
    {
        float time = this.frame.getTime() - fighter.shotTick;

        if (fighter.weapon != Weapon.BOW || time < 0F || time > fighter.shotFlight + (fighter.shotHits ? 0F : STUCK)) return false;

        double dx = fighter.shotX - fighter.shotFromX;
        double dy = fighter.shotY - fighter.shotFromY;
        double dz = fighter.shotZ - fighter.shotFromZ;
        double length = Math.hypot(dx, dz);
        double arc = length * 0.28D;
        float at = Math.min(1F, time / fighter.shotFlight);
        double slope = dy + arc * (1D - 2D * at);
        double y = Lerps.lerp(fighter.shotFromY, fighter.shotY, at) + arc * at * (1D - at);

        this.frame.push(fighter.shotFromX + dx * at, y, fighter.shotFromZ + dz * at);
        this.frame.stack.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.atan2(dx, dz)));
        this.frame.stack.multiply(RotationAxis.POSITIVE_X.rotation((float) -Math.atan2(slope, Math.max(0.01D, length))));

        return true;
    }

    /** Get the string and the arrow of a bow to where the hand is. */
    public static void updateBow(ModelForm bow, float time, boolean shooting)
    {
        float drawn = !shooting || time < 9F || time > 18.4F ? 0F : Math.min(1F, (time - 9F) / 6F);

        Weapons.drawBow(bow, drawn * drawn * (3F - 2F * drawn), shooting && time > 7F && time < 18F);
    }

    /** All at once, after everything solid. */
    public void draw()
    {
        Batch.flush();

        if (this.shapes.isEmpty()) return;

        BufferBuilder builder = CrowdGuides.begin();

        for (Shape shape : this.shapes)
        {
            shape.draw(builder, this.frame.stack);
        }

        CrowdGuides.end(builder, true);
    }
}
