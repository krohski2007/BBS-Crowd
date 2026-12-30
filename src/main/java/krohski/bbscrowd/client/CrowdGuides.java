package krohski.bbscrowd.client;

import com.mojang.blaze3d.systems.RenderSystem;
import krohski.bbscrowd.sim.CrowdArea;
import krohski.bbscrowd.sim.CrowdInput;
import krohski.bbscrowd.sim.CrowdPath;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSShaders;
import mchorse.bbs_mod.graphics.Draw;
import mchorse.bbs_mod.resources.Link;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

import java.util.function.Consumer;

/** Drawing of everything that shows up only while editing, and of the boxes clicks land on. */
public class CrowdGuides
{
    private static final int[] ROUTES = {0x33ccff, 0xffcc33, 0x66ff66, 0xff66cc, 0xaa88ff, 0xff8844};
    private static final Link PIXEL = Link.assets("textures/pixel.png");

    public static int getRouteColor(int route)
    {
        return ROUTES[Math.floorMod(route, ROUTES.length)];
    }

    public static int getAreaColor(int type)
    {
        return switch (type)
        {
            case CrowdArea.AVOID -> 0xff8833;
            case CrowdArea.GATHER -> 0xffdd33;
            case CrowdArea.DANGER -> 0xff3333;
            case CrowdArea.FOCUS -> 0x66ddff;
            default -> 0x55dd77;
        };
    }

    /* Lines and boxes */

    public static BufferBuilder begin()
    {
        BufferBuilder builder = Tessellator.getInstance().getBuffer();

        builder.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        return builder;
    }

    /** Drawn over everything, so that nothing hides them. */
    public static void end(BufferBuilder builder)
    {
        end(builder, false);
    }

    public static void end(BufferBuilder builder, boolean depth)
    {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();

        if (depth) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();

        RenderSystem.depthMask(!depth);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        BufferRenderer.drawWithGlobalProgram(builder.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
    }

    public static void box(BufferBuilder builder, MatrixStack stack, float x1, float y1, float z1, float x2, float y2, float z2, int color, float alpha)
    {
        Draw.fillBox(builder, stack, x1, y1, z1, x2, y2, z2, (color >> 16 & 0xff) / 255F, (color >> 8 & 0xff) / 255F, (color & 0xff) / 255F, alpha);
    }

    /** A strip lying on the ground. */
    private static void line(BufferBuilder builder, MatrixStack stack, double x1, double y1, double z1, double x2, double y2, double z2, float width, int color, float alpha)
    {
        double length = Math.hypot(x2 - x1, z2 - z1);

        if (length < 1.0E-4D)
        {
            return;
        }

        float sideX = (float) (-(z2 - z1) / length * width / 2D);
        float sideZ = (float) ((x2 - x1) / length * width / 2D);

        Draw.fillQuad(builder, stack,
            (float) x1 - sideX, (float) y1, (float) z1 - sideZ,
            (float) x1 + sideX, (float) y1, (float) z1 + sideZ,
            (float) x2 + sideX, (float) y2, (float) z2 + sideZ,
            (float) x2 - sideX, (float) y2, (float) z2 - sideZ,
            (color >> 16 & 0xff) / 255F, (color >> 8 & 0xff) / 255F, (color & 0xff) / 255F, alpha
        );
    }

    public static void renderPaths(MatrixStack stack, CrowdInput input, double x, double y, double z)
    {
        if (input.paths.isEmpty() || input.behavior == CrowdInput.WANDER || input.behavior == CrowdInput.STAND)
        {
            return;
        }

        BufferBuilder builder = begin();

        for (int i = 0; i < input.paths.size(); i++)
        {
            CrowdPath path = input.paths.get(i);
            int color = getRouteColor(i);

            for (int j = 1; j < path.getSamples(); j++)
            {
                double x1 = path.getX(j - 1) - x;
                double y1 = path.getY(j - 1) - y + 0.05D;
                double z1 = path.getZ(j - 1) - z;
                double x2 = path.getX(j) - x;
                double y2 = path.getY(j) - y + 0.05D;
                double z2 = path.getZ(j) - z;
                double length = Math.hypot(x2 - x1, z2 - z1);

                line(builder, stack, x1, y1, z1, x2, y2, z2, 0.12F, color, 0.95F);

                if (length > 1.0E-4D && input.pathWidth > 0D)
                {
                    /* The sides of the way */
                    double sideX = -(z2 - z1) / length * input.pathWidth / 2D;
                    double sideZ = (x2 - x1) / length * input.pathWidth / 2D;

                    line(builder, stack, x1 + sideX, y1, z1 + sideZ, x2 + sideX, y2, z2 + sideZ, 0.05F, color, 0.5F);
                    line(builder, stack, x1 - sideX, y1, z1 - sideZ, x2 - sideX, y2, z2 - sideZ, 0.05F, color, 0.5F);
                }
            }
        }

        end(builder);
    }

    /* Picking */

    private static BufferBuilder picking;
    private static boolean picked;

    public static void beginPicking()
    {
        picking = Tessellator.getInstance().getBuffer();
        picking.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        picked = false;
    }

    /** @param setup expected to call {@link #setPicker} */
    public static void endPicking(Runnable setup)
    {
        BufferBuilder builder = picking;

        picking = null;

        if (!picked)
        {
            /* Nothing in there, but it has to be closed all the same */
            BufferBuilder.BuiltBuffer buffer = builder.endNullable();

            if (buffer != null) buffer.release();

            return;
        }

        setup.run();
        BBSModClient.getTextures().bindTexture(PIXEL);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        BufferRenderer.drawWithGlobalProgram(builder.end());
        RenderSystem.enableCull();
    }

    public static void setPicker(Consumer<ShaderProgram> target)
    {
        target.accept(BBSShaders.getPickerModelsProgram());
        RenderSystem.setShader(BBSShaders::getPickerModelsProgram);
    }

    public static void pickBox(MatrixStack stack, float x1, float y1, float z1, float x2, float y2, float z2)
    {
        Matrix4f m = stack.peek().getPositionMatrix();

        quad(m, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        quad(m, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(m, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(m, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
        quad(m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(m, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);

        picked = true;
    }

    private static void quad(Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4)
    {
        vertex(m, x1, y1, z1);
        vertex(m, x2, y2, z2);
        vertex(m, x3, y3, z3);
        vertex(m, x4, y4, z4);
    }

    private static void vertex(Matrix4f m, float x, float y, float z)
    {
        picking.vertex(m, x, y, z).color(1F, 1F, 1F, 1F).texture(0.5F, 0.5F).overlay(OverlayTexture.DEFAULT_UV).light(0).normal(0F, 1F, 0F).next();
    }
}
