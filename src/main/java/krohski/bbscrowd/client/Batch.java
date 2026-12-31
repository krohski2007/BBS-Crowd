package krohski.bbscrowd.client;

import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.client.BBSShaders;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.data.model.Model;
import mchorse.bbs_mod.cubic.data.model.ModelCube;
import mchorse.bbs_mod.cubic.data.model.ModelGroup;
import mchorse.bbs_mod.cubic.data.model.ModelQuad;
import mchorse.bbs_mod.cubic.data.model.ModelVertex;
import mchorse.bbs_mod.cubic.render.CubicRenderer;
import mchorse.bbs_mod.cubic.render.CubicCubeRenderer;
import mchorse.bbs_mod.cubic.render.ICubicRenderer;
import mchorse.bbs_mod.forms.FormTranslucentQueue;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.utils.FormMaterialLevels;
import mchorse.bbs_mod.forms.renderers.utils.FormOverlay;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.obj.shapes.ShapeKeys;
import mchorse.bbs_mod.utils.MathUtils;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * BBS tells the graphics card about every single bone of a model, which is a lot to say about a
 * hundred people. In a crowd they are put together first, and those who wear the same go in one.
 *
 * <p>Whatever is out of the ordinary, such as something see-through, is left to BBS.</p>
 */
public final class Batch implements ICubicRenderer
{
    /** From here on nobody can tell whether there is a gap at the back of an elbow */
    private static final float DETAILS = 24F;
    /** Per corner: a place, a direction, and where it is on the texture */
    private static final int SIZE = 8;

    private static final Batch INSTANCE = new Batch();

    /** The corners of a bone, four by four */
    private record Piece(float[] corners, float[] joint)
    {}

    private record Look(Texture texture, ShaderProgram program, boolean culling)
    {}

    private final Map<Model, Map<ModelGroup, Piece>> pieces = new WeakHashMap<>();
    private final Map<Look, BufferBuilder> builders = new LinkedHashMap<>();
    private final List<BufferBuilder> spare = new ArrayList<>();

    private boolean active;
    private boolean details;

    /* What is being put together right now */
    private Map<ModelGroup, Piece> model;
    private BufferBuilder builder;
    private final Color color = new Color();
    private int light;
    private int overlay;

    private Batch()
    {}

    /** From now on models are put together, until the end. */
    public static void begin()
    {
        INSTANCE.active = true;
        INSTANCE.details = true;
    }

    public static void setDistance(StageFrame frame)
    {
        INSTANCE.details = !frame.shadowPass && frame.getDistance() < DETAILS;
    }

    public static void end()
    {
        flush();
        INSTANCE.active = false;
    }

    /** Draw everyone there is so far. */
    public static void flush()
    {
        if (!INSTANCE.builders.isEmpty()) INSTANCE.draw();
    }

    /**
     * Called instead of the usual drawing.
     *
     * @return whether it's taken care of
     */
    public static boolean add(ModelInstance instance, MatrixStack stack, Supplier<ShaderProgram> program, Color color, int light, int overlay, ShapeKeys keys)
    {
        return INSTANCE.active && INSTANCE.put(instance, stack, program, color, light, overlay, keys);
    }

    private boolean put(ModelInstance instance, MatrixStack stack, Supplier<ShaderProgram> supplier, Color color, int light, int overlay, ShapeKeys keys)
    {
        if (color.a < 1F || !(instance.model instanceof Model model) || !instance.isVAORendered() || instance.materials.size() > 1) return false;
        if (keys != null && !keys.shapeKeys.isEmpty() || !(instance.form instanceof ModelForm form)) return false;

        String material = instance.materials.isEmpty() ? "" : instance.materials.get(0);

        if (FormOverlay.combine(form, material, null) != null || FormMaterialLevels.materialColor(form, material) != null || FormMaterialLevels.materialGlow(form, material) > 0F
            || FormMaterialLevels.materialCulling(form, material) != mchorse.bbs_mod.forms.forms.utils.FormMaterial.CULLING_MODEL || !FormMaterialLevels.materialVisible(form, material)) return false;

        Map<ModelGroup, Piece> pieces = this.pieces.get(model);

        if (pieces == null)
        {
            pieces = create(model);
            this.pieces.put(model, pieces);
        }

        if (pieces.isEmpty()) return false;

        for (ModelGroup group : pieces.keySet()) if (group.color.a < 1F || group.overlay.a > 0F) return false;

        ShaderProgram program = supplier.get();
        Texture texture = BBSModClient.getTextures().getLastBound();

        if (program == null || texture == null || FormTranslucentQueue.needsSplit(program, null, texture, 1F)) return false;

        this.model = pieces;
        this.builder = this.builders.computeIfAbsent(new Look(texture, program, instance.isCulling()), (look) -> this.createBuilder());
        this.color.copy(color);
        this.light = light;
        this.overlay = overlay;

        CubicRenderer.processRenderModel(this, null, stack, model);

        return true;
    }

    private BufferBuilder createBuilder()
    {
        BufferBuilder builder = this.spare.isEmpty() ? new BufferBuilder(1 << 16) : this.spare.remove(this.spare.size() - 1);

        builder.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);

        return builder;
    }

    @Override
    public boolean renderGroup(BufferBuilder unused, MatrixStack stack, ModelGroup group, Model model)
    {
        Piece piece = this.model.get(group);

        if (piece == null) return false;

        this.write(piece.corners, stack, group);

        if (this.details && piece.joint.length > 0) this.write(piece.joint, stack, group);

        return false;
    }

    private void write(float[] corners, MatrixStack stack, ModelGroup group)
    {
        Matrix4f m = stack.peek().getPositionMatrix();
        Matrix3f n = stack.peek().getNormalMatrix();
        float r = this.color.r * group.color.r;
        float g = this.color.g * group.color.g;
        float b = this.color.b * group.color.b;
        int light = this.light;

        if (group.lighting > 0F)
        {
            light = (int) Lerps.lerp(light & 0xffff, LightmapTextureManager.MAX_BLOCK_LIGHT_COORDINATE, MathUtils.clamp(group.lighting, 0F, 1F)) | light & 0xffff0000;
        }

        for (int i = 0; i < corners.length; i += SIZE)
        {
            float x = corners[i], y = corners[i + 1], z = corners[i + 2];
            float nx = corners[i + 3], ny = corners[i + 4], nz = corners[i + 5];

            this.builder.vertex(
                m.m00() * x + m.m10() * y + m.m20() * z + m.m30(),
                m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
                m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
                r, g, b, 1F, corners[i + 6], corners[i + 7], this.overlay, light,
                n.m00() * nx + n.m10() * ny + n.m20() * nz,
                n.m01() * nx + n.m11() * ny + n.m21() * nz,
                n.m02() * nx + n.m12() * ny + n.m22() * nz
            );
        }
    }

    /** The same state BBS draws models in. */
    private void draw()
    {
        GameRenderer renderer = MinecraftClient.getInstance().gameRenderer;
        Texture last = BBSModClient.getTextures().getLastBound();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        renderer.getLightmapTextureManager().enable();
        renderer.getOverlayTexture().setupOverlayColor();

        for (Map.Entry<Look, BufferBuilder> entry : this.builders.entrySet())
        {
            Look look = entry.getKey();
            BufferBuilder builder = entry.getValue();

            if (!look.culling) RenderSystem.disableCull();

            BBSModClient.getTextures().bindTexture(look.texture);

            if (!BBSRendering.isIrisShadersEnabled())
            {
                GlUniform normal = look.program.getUniform("NormalMat");

                /* Everything has been turned already */
                if (normal != null) normal.set(new Matrix3f());
            }

            RenderSystem.setShader(() -> look.program);
            BufferRenderer.drawWithGlobalProgram(builder.end());

            if (!look.culling) RenderSystem.enableCull();

            if (this.spare.size() < 64) this.spare.add(builder);
        }

        this.builders.clear();
        renderer.getLightmapTextureManager().disable();
        renderer.getOverlayTexture().teardownOverlayColor();
        RenderSystem.disableBlend();

        if (last != null) BBSModClient.getTextures().bindTexture(last);
    }

    /* Bones */

    /** @return nothing at all for models that are more than cubes */
    private static Map<ModelGroup, Piece> create(Model model)
    {
        Map<ModelGroup, Piece> pieces = new IdentityHashMap<>();

        for (ModelGroup group : model.getAllGroups())
        {
            if (!group.meshes.isEmpty()) return Map.of();
            if (group.cubes.isEmpty()) continue;

            List<Float> corners = new ArrayList<>();
            List<Float> joint = new ArrayList<>();

            for (ModelCube cube : group.cubes)
            {
                /* What fills the back of an elbow is made of thin slices */
                boolean slice = cube.size.y < 0.7F && cube.rotate.x != 0F && group.cubes.size() > 8;
                MatrixStack stack = new MatrixStack();

                CubicCubeRenderer.moveToPivot(stack, cube.pivot);
                CubicCubeRenderer.rotate(stack, cube.rotate);
                CubicCubeRenderer.moveBackFromPivot(stack, cube.pivot);

                for (ModelQuad quad : cube.quads)
                {
                    int count = quad.vertices.size();

                    if (count != 3 && count != 4) continue;
                    if (slice && isBlank(quad)) continue;

                    for (int i = 0; i < 4; i++)
                    {
                        ModelVertex vertex = quad.vertices.get(Math.min(i, count - 1));
                        org.joml.Vector3f place = stack.peek().getPositionMatrix().transformPosition(new org.joml.Vector3f(vertex.vertex));
                        org.joml.Vector3f normal = stack.peek().getNormalMatrix().transform(new org.joml.Vector3f(vertex.normal));

                        java.util.Collections.addAll(slice ? joint : corners, place.x, place.y, place.z, normal.x, normal.y, normal.z, vertex.uv.x, vertex.uv.y);
                    }
                }
            }

            pieces.put(group, new Piece(toArray(corners), toArray(joint)));
        }

        return pieces;
    }

    /** The inside of the slices is painted with the corner of the skin that has nothing on it. */
    private static boolean isBlank(ModelQuad quad)
    {
        for (ModelVertex vertex : quad.vertices)
        {
            if (vertex.uv.x > 4.01F / 64F || vertex.uv.y > 3.01F / 64F) return false;
        }

        return true;
    }

    private static float[] toArray(List<Float> list)
    {
        float[] array = new float[list.size()];

        for (int i = 0; i < array.length; i++) array[i] = list.get(i);

        return array;
    }
}
