package krohski.bbscrowd.client;

import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.client.renderer.ModelBlockEntityRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.utils.MathUtils;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** One frame of whatever goes on in the world: when it is, where it is, and what can be seen of it. */
public class StageFrame
{
    public final FormRenderingContext context;
    public final MatrixStack stack;
    /** Whether it's in the world, and not in some preview */
    public final boolean film;
    public final World world;
    /** The tick, and how far the next one has come */
    public final int tick;
    public final float between;
    public final boolean shadowPass;
    public final boolean picking;

    private final double originX;
    private final double originY;
    private final double originZ;
    private final boolean cull;
    private final boolean shadows;
    private final double reach;
    private final float glow;

    private final Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
    private final float marginX;
    private final float marginY;
    private final boolean perspective;
    private final Vector3f center = new Vector3f();
    private final Vector4f clip = new Vector4f();

    /** How far the last thing that was looked at is away */
    private float distance;

    /**
     * @param relative whether it hangs onto something else than the world
     * @param reach how far away things are still drawn
     * @param lighting how much of the world's light counts
     */
    public StageFrame(FormRenderingContext context, boolean film, int tick, float between, double x, double y, double z, boolean relative, boolean shadows, double reach, float lighting)
    {
        this.context = context;
        this.stack = context.stack;
        this.film = film;
        this.world = context.entity == null ? null : context.entity.getWorld();
        this.tick = tick;
        this.between = between;
        this.originX = x;
        this.originY = y;
        this.originZ = z;
        this.shadowPass = BBSRendering.isIrisShadowPass();
        this.picking = context.isPicking();
        this.cull = !this.shadowPass && !context.ui && !(film && relative);
        this.shadows = shadows && film && !this.shadowPass && !this.picking && !relative;
        this.reach = film ? reach : Double.MAX_VALUE;
        this.glow = 1F - MathUtils.clamp(lighting, 0F, 1F);

        this.marginX = Math.abs(this.projection.m00());
        this.marginY = Math.abs(this.projection.m11());
        this.perspective = this.projection.m23() != 0F;
        this.projection.mul(RenderSystem.getModelViewMatrix());
    }

    public double getOriginX()
    {
        return this.originX;
    }

    public double getOriginY()
    {
        return this.originY;
    }

    public double getOriginZ()
    {
        return this.originZ;
    }

    public float getTime()
    {
        return this.tick + this.between;
    }

    /** Go to a place in the world. The stack has to be popped after that, whatever comes back. */
    public void push(double x, double y, double z)
    {
        this.stack.push();
        this.stack.translate(x - this.originX, y - this.originY, z - this.originZ);
    }

    /** Whether something of that size around the place the stack is at can be seen. */
    public boolean isVisible(float radius)
    {
        this.stack.peek().getPositionMatrix().transformPosition(this.center.set(0F, 1F, 0F));
        this.distance = this.center.length();

        if (!this.cull) return true;
        if (this.distance > this.reach) return false;
        if (!this.perspective) return true;

        this.projection.transform(this.clip.set(this.center, 1F));

        return this.clip.w >= -radius && Math.abs(this.clip.x) <= this.clip.w + this.marginX * radius && Math.abs(this.clip.y) <= this.clip.w + this.marginY * radius;
    }

    public float getDistance()
    {
        return this.distance;
    }

    public int getLight(double x, double y, double z)
    {
        if (!this.film || this.world == null) return this.context.light;

        BlockPos pos = BlockPos.ofFloored(x, y + 0.5D, z);
        int light = LightmapTextureManager.pack(this.world.getLightLevel(LightType.BLOCK, pos), this.world.getLightLevel(LightType.SKY, pos));
        int u = (int) Lerps.lerp(light & 0xffff, LightmapTextureManager.MAX_BLOCK_LIGHT_COORDINATE, this.glow);

        return u | (light >> 16 & 0xffff) << 16;
    }

    /** A shadow like the ones entities have, where the stack is at. */
    public void drawShadow(double x, double y, double z, float radius, float opacity)
    {
        if (!this.shadows || opacity <= 0F) return;

        VertexConsumerProvider consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();

        ModelBlockEntityRenderer.renderShadow(consumers, this.stack, this.between, x, y, z, 0F, 0F, 0F, radius, opacity);
    }
}
