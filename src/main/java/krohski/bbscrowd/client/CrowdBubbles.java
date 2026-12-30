package krohski.bbscrowd.client;

import com.mojang.blaze3d.systems.RenderSystem;
import krohski.bbscrowd.sim.CrowdAgent;
import krohski.bbscrowd.sim.CrowdMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

/** What people say, above their heads. */
public class CrowdBubbles
{
    private static final int DURATION = 45;

    /** What this one is saying right now, or null. The same at any tick, however it was reached. */
    public static String getText(CrowdAgent agent, int tick, String phrases)
    {
        String[] lines;
        int since;
        long look;

        if (tick < agent.bumpUntil)
        {
            /* When it was run into isn't known, but when it gets over it is */
            lines = CrowdKeys.lang("phrases.bump").get().split("\\|");
            look = CrowdAgent.mix(agent.bumpUntil * 31L + agent.index);
            since = 0;
        }
        else if (agent.mode == CrowdMode.TALK || agent.mode == CrowdMode.REACT || agent.mode == CrowdMode.STROLL)
        {
            lines = (phrases.isBlank() ? CrowdKeys.lang("phrases.default").get() : phrases).split("\\|");
            since = tick - agent.modeStart;
            look = CrowdAgent.mix(agent.modeStart * 7919L + agent.index * 31L + agent.crowd);

            /* Not everyone at once */
            if ((look >>> 50 & 3L) == 0L) return null;
        }
        else
        {
            return null;
        }

        if (since > DURATION || lines.length == 0) return null;

        String line = lines[(int) Math.floorMod(look, (long) lines.length)].trim();

        return line.isEmpty() ? null : line;
    }

    public static void render(MatrixStack stack, String text, float height, float alpha)
    {
        MinecraftClient client = MinecraftClient.getInstance();
        TextRenderer font = client.textRenderer;
        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
        int opacity = (int) (alpha * 255F);

        if (opacity < 26) return;

        stack.push();
        stack.translate(0F, height + 0.35F, 0F);
        stack.multiply(client.gameRenderer.getCamera().getRotation());
        stack.scale(-0.0175F, -0.0175F, 0.0175F);

        Matrix4f matrix = stack.peek().getPositionMatrix();
        float x = -font.getWidth(text) / 2F;

        font.draw(text, x, 0F, 0x1c2426 | opacity << 24, false, matrix, consumers, TextRenderer.TextLayerType.NORMAL, 0xf4f7f6 | (int) (opacity * 0.9F) << 24, LightmapTextureManager.MAX_LIGHT_COORDINATE);
        consumers.draw();
        stack.pop();

        /* Text turns this off when it's done, and models would be seen through walls */
        RenderSystem.enableDepthTest();
    }
}
