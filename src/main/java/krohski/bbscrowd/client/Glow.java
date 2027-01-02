package krohski.bbscrowd.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Light that can be seen: the beams of cars, what they light up on the road, and the flashes of sirens. */
public class Glow
{
    private static final int SEGMENTS = 20;

    private interface Shape
    {
        public void draw(BufferBuilder builder);
    }

    private final StageFrame frame;
    private final List<Shape> shapes = new ArrayList<>();

    public Glow(StageFrame frame)
    {
        this.frame = frame;
    }

    /** The stack as it is now, for later. */
    private Matrix4f here()
    {
        return new Matrix4f(this.frame.stack.peek().getPositionMatrix());
    }

    private static void vertex(BufferBuilder builder, Matrix4f matrix, float x, float y, float z, int color, float alpha)
    {
        float light = Math.max(0F, Math.min(1F, alpha));

        /* How strong it is goes into the color: shader packs leave out what is nearly transparent, which cuts hard edges */
        builder.vertex(matrix, x, y, z).color((int) ((color >> 16 & 255) * light), (int) ((color >> 8 & 255) * light), (int) ((color & 255) * light), 255).next();
    }

    /**
     * From a headlight straight ahead, which is along Z.
     *
     * @param x where the light is, in the frame of the car
     */
    public void addBeam(float x, float y, float z, float length, float alpha)
    {
        Matrix4f matrix = this.here();
        int color = 0xfff0cc;

        this.shapes.add((builder) ->
        {
            /* Cones in each other, so that it gets softer towards the outside, and where they meet the road */
            for (int layer = 0; layer < 5; layer++)
            {
                float near = 0.09F + layer * 0.025F;
                float far = 0.45F + layer * 0.42F;
                float strength = alpha * (0.075F - layer * 0.012F);

                for (int i = 0; i < SEGMENTS; i++)
                {
                    double a = Math.PI * 2D * i / SEGMENTS;
                    double b = Math.PI * 2D * (i + 1) / SEGMENTS;
                    float ax = (float) Math.cos(a), ay = (float) Math.sin(a);
                    float bx = (float) Math.cos(b), by = (float) Math.sin(b);
                    float drop = y * 0.3F;

                    vertex(builder, matrix, x + ax * near, y + ay * near, z, color, strength);
                    vertex(builder, matrix, x + bx * near, y + by * near, z, color, strength);
                    vertex(builder, matrix, x + bx * far, y - drop + by * far * 0.6F, z + length, color, 0F);
                    vertex(builder, matrix, x + ax * near, y + ay * near, z, color, strength);
                    vertex(builder, matrix, x + bx * far, y - drop + by * far * 0.6F, z + length, color, 0F);
                    vertex(builder, matrix, x + ax * far, y - drop + ay * far * 0.6F, z + length, color, 0F);
                }
            }
        });
    }

    /** A patch of light on the ground, brightest in the middle. */
    public void addPool(float x, float y, float z, float radiusX, float radiusZ, int color, float alpha)
    {
        Matrix4f matrix = this.here();

        this.shapes.add((builder) ->
        {
            float[] rings = {0F, 0.35F, 0.7F, 1F};
            float[] light = {1F, 0.72F, 0.24F, 0F};

            for (int r = 0; r < 3; r++)
            {
                for (int i = 0; i < SEGMENTS * 2; i++)
                {
                    double a = Math.PI * i / SEGMENTS;
                    double b = Math.PI * (i + 1) / SEGMENTS;
                    float ax = (float) Math.cos(a) * radiusX, az = (float) Math.sin(a) * radiusZ;
                    float bx = (float) Math.cos(b) * radiusX, bz = (float) Math.sin(b) * radiusZ;
                    float in = rings[r], out = rings[r + 1];

                    vertex(builder, matrix, x + ax * in, y, z + az * in, color, alpha * light[r]);
                    vertex(builder, matrix, x + bx * in, y, z + bz * in, color, alpha * light[r]);
                    vertex(builder, matrix, x + bx * out, y, z + bz * out, color, alpha * light[r + 1]);
                    vertex(builder, matrix, x + ax * in, y, z + az * in, color, alpha * light[r]);
                    vertex(builder, matrix, x + bx * out, y, z + bz * out, color, alpha * light[r + 1]);
                    vertex(builder, matrix, x + ax * out, y, z + az * out, color, alpha * light[r + 1]);
                }
            }
        });
    }

    /** Around a lamp, turned to the camera. */
    public void addHalo(float x, float y, float z, float radius, int color, float alpha)
    {
        Matrix4f matrix = this.here();
        org.joml.Vector3f center = matrix.transformPosition(new org.joml.Vector3f(x, y, z));
        /* What is left of it is a place in front of the camera, without any turn */
        Matrix4f flat = new Matrix4f().translation(center).rotate(net.minecraft.client.MinecraftClient.getInstance().gameRenderer.getCamera().getRotation());

        this.shapes.add((builder) ->
        {
            for (int i = 0; i < SEGMENTS; i++)
            {
                double a = Math.PI * 2D * i / SEGMENTS;
                double b = Math.PI * 2D * (i + 1) / SEGMENTS;

                vertex(builder, flat, 0F, 0F, 0F, color, alpha);
                vertex(builder, flat, (float) Math.cos(a) * radius, (float) Math.sin(a) * radius, 0F, color, 0F);
                vertex(builder, flat, (float) Math.cos(b) * radius, (float) Math.sin(b) * radius, 0F, color, 0F);
            }
        });
    }

    /** Flat on the ground, soft on both sides. */
    public void addRing(float radius, float width, float x, float y, int color, float alpha)
    {
        if (alpha <= 0F || radius <= 0F) return;

        Matrix4f matrix = this.here();

        this.shapes.add((builder) ->
        {
            float[] rings = {Math.max(0F, radius - width), radius, radius + width};

            for (int r = 0; r < 2; r++)
            {
                for (int i = 0; i < SEGMENTS * 2; i++)
                {
                    double a = Math.PI * i / SEGMENTS;
                    double b = Math.PI * (i + 1) / SEGMENTS;
                    float ax = (float) Math.cos(a), az = (float) Math.sin(a);
                    float bx = (float) Math.cos(b), bz = (float) Math.sin(b);
                    float in = r == 0 ? 0F : alpha, out = r == 0 ? alpha : 0F;

                    vertex(builder, matrix, x + ax * rings[r], y, az * rings[r], color, in);
                    vertex(builder, matrix, x + bx * rings[r], y, bz * rings[r], color, in);
                    vertex(builder, matrix, x + bx * rings[r + 1], y, bz * rings[r + 1], color, out);
                    vertex(builder, matrix, x + ax * rings[r], y, az * rings[r], color, in);
                    vertex(builder, matrix, x + bx * rings[r + 1], y, bz * rings[r + 1], color, out);
                    vertex(builder, matrix, x + ax * rings[r + 1], y, az * rings[r + 1], color, out);
                }
            }
        });
    }

    /** From one place to another, always turned to the camera, brightest along the middle. */
    public void addLine(float x1, float y1, float z1, float x2, float y2, float z2, float width, int color, float alpha)
    {
        if (alpha <= 0F) return;

        Matrix4f matrix = this.here();
        Vector3f from = matrix.transformPosition(new Vector3f(x1, y1, z1));
        Vector3f to = matrix.transformPosition(new Vector3f(x2, y2, z2));
        /* The camera is where everything is counted from */
        Vector3f side = new Vector3f(to).sub(from).cross(new Vector3f(from).add(to).mul(-0.5F));

        if (side.lengthSquared() < 1.0E-9F) return;

        side.normalize().mul(width);

        Matrix4f none = new Matrix4f();

        this.shapes.add((builder) ->
        {
            for (int i = -1; i <= 1; i += 2)
            {
                float sx = side.x * i, sy = side.y * i, sz = side.z * i;

                vertex(builder, none, from.x, from.y, from.z, color, alpha);
                vertex(builder, none, to.x, to.y, to.z, color, alpha);
                vertex(builder, none, to.x + sx, to.y + sy, to.z + sz, color, 0F);
                vertex(builder, none, from.x, from.y, from.z, color, alpha);
                vertex(builder, none, to.x + sx, to.y + sy, to.z + sz, color, 0F);
                vertex(builder, none, from.x + sx, from.y + sy, from.z + sz, color, 0F);
            }
        });
    }

    /** Light that goes up from the ground, and gets lost on the way. */
    public void addColumn(float radius, float height, int color, float alpha)
    {
        if (alpha <= 0F) return;

        Matrix4f matrix = this.here();

        this.shapes.add((builder) ->
        {
            for (int i = 0; i < SEGMENTS; i++)
            {
                double a = Math.PI * 2D * i / SEGMENTS;
                double b = Math.PI * 2D * (i + 1) / SEGMENTS;
                float ax = (float) Math.cos(a) * radius, az = (float) Math.sin(a) * radius;
                float bx = (float) Math.cos(b) * radius, bz = (float) Math.sin(b) * radius;

                vertex(builder, matrix, ax, 0F, az, color, alpha);
                vertex(builder, matrix, bx, 0F, bz, color, alpha);
                vertex(builder, matrix, bx, height, bz, color, 0F);
                vertex(builder, matrix, ax, 0F, az, color, alpha);
                vertex(builder, matrix, bx, height, bz, color, 0F);
                vertex(builder, matrix, ax, height, az, color, 0F);
            }
        });
    }

    /** Half of a bubble: clear in the middle, bright along the edge, with waves that go down it. */
    public void addDome(float radius, float time, int color, float alpha)
    {
        if (alpha <= 0F || radius <= 0F) return;

        Matrix4f matrix = this.here();
        Vector3f center = matrix.transformPosition(new Vector3f());
        int rows = 9;
        int columns = 28;

        this.shapes.add((builder) ->
        {
            for (int r = 0; r < rows; r++)
            {
                for (int i = 0; i < columns; i++)
                {
                    this.domeVertex(builder, matrix, center, radius, r, i, rows, columns, time, color, alpha);
                    this.domeVertex(builder, matrix, center, radius, r, i + 1, rows, columns, time, color, alpha);
                    this.domeVertex(builder, matrix, center, radius, r + 1, i + 1, rows, columns, time, color, alpha);
                    this.domeVertex(builder, matrix, center, radius, r, i, rows, columns, time, color, alpha);
                    this.domeVertex(builder, matrix, center, radius, r + 1, i + 1, rows, columns, time, color, alpha);
                    this.domeVertex(builder, matrix, center, radius, r + 1, i, rows, columns, time, color, alpha);
                }
            }
        });
    }

    private void domeVertex(BufferBuilder builder, Matrix4f matrix, Vector3f center, float radius, int row, int column, int rows, int columns, float time, int color, float alpha)
    {
        double up = Math.PI / 2D * row / rows;
        double around = Math.PI * 2D * column / columns;
        float x = (float) (Math.cos(around) * Math.cos(up)) * radius;
        float y = (float) Math.sin(up) * radius;
        float z = (float) (Math.sin(around) * Math.cos(up)) * radius;
        Vector3f place = matrix.transformPosition(new Vector3f(x, y, z));
        Vector3f normal = new Vector3f(place).sub(center).normalize();
        float edge = 1F - Math.abs(normal.dot(new Vector3f(place).normalize()));
        float wave = 0.5F + 0.5F * (float) Math.sin(up * 9D + time * 0.22D + Math.sin(around * 3D) * 0.8D);

        vertex(builder, matrix, x, y, z, color, alpha * (0.07F + edge * edge * 0.55F + wave * 0.07F));
    }

    /** All at once, after everything solid: light adds up, and hides nothing. */
    public void draw()
    {
        Batch.flush();

        if (this.shapes.isEmpty()) return;

        BufferBuilder builder = Tessellator.getInstance().getBuffer();

        builder.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        for (Shape shape : this.shapes) shape.draw(builder);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        /* The program of lightning: with the plain one, shader packs give every triangle a single color */
        RenderSystem.setShader(GameRenderer::getRenderTypeLightningProgram);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        BufferRenderer.drawWithGlobalProgram(builder.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        this.shapes.clear();
    }
}
