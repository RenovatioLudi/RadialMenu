package gtnhqol.radialmenu.legacy;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
//#if <=1.21.1
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
//#else
import java.lang.reflect.Field;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;
//#endif
//#if >=26.4
import net.minecraft.client.gui.GuiPipeline;
//#elif >=26.1.2
import net.minecraft.client.renderer.RenderPipelines;
//#endif
//#if 26.1.2 26.2
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#elif 26.3
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//#endif

/**
 * Every draw the screens make, on the game's gui renderer. The only file that knows how a version draws: the screens
 * keep the original's calls and reach the game through here.
 */
public final class Gfx {

    //#if <=1.21.1
    private static GuiGraphics g;
    //#else
    private static GuiGraphicsExtractor g;
    private static GuiRenderState renderState;
    private static Field renderStateField;
    /** The scissor in force, in gui pixels, which geometry submitted by hand has to carry itself. */
    private static ScreenRectangle scissor;
    //#endif
    private static int depth;

    private Gfx() {}

    public static boolean isDrawing() {
        return g != null;
    }

    //#if <=1.21.1
    public static void begin(GuiGraphics target) {
        g = target;
        depth = 0;
    }

    public static void end() {
        unwind();
        flush();
        g = null;
    }
    //#else
    public static void begin(GuiGraphicsExtractor target) {
        g = target;
        depth = 0;
        renderState = renderStateOf(target);
        scissor = null;
    }

    public static void end() {
        unwind();
        g = null;
        renderState = null;
    }

    private static GuiRenderState renderStateOf(GuiGraphicsExtractor target) {
        try {
            if (renderStateField == null) {
                for (Field field : GuiGraphicsExtractor.class.getDeclaredFields()) {
                    if (field.getType() == GuiRenderState.class) {
                        field.setAccessible(true);
                        renderStateField = field;
                        break;
                    }
                }
            }
            return (GuiRenderState) renderStateField.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    //#endif

    private static void flush() {
        //#if <=1.21.1
        if (g != null) g.flush();
        //#endif
    }

    /** Puts what follows above everything drawn so far: tooltips. */
    public static void topLayer() {
        push();
        //#if <=1.21.1
        flush();
        g.pose().translate(0, 0, 400);
        //#else
        g.nextStratum();
        //#endif
    }

    public static void push() {
        //#if <=1.21.1
        g.pose().pushPose();
        //#else
        g.pose().pushMatrix();
        //#endif
        depth++;
    }

    public static void pop() {
        if (g == null || depth == 0) return;
        flush();
        //#if <=1.21.1
        g.pose().popPose();
        //#else
        g.pose().popMatrix();
        //#endif
        depth--;
    }

    private static void unwind() {
        while (depth > 0) pop();
    }

    public static void translate(float x, float y) {
        //#if <=1.21.1
        g.pose().translate(x, y, 0);
        //#else
        g.pose().translate(x, y);
        //#endif
    }

    public static void scale(float x, float y) {
        //#if <=1.21.1
        g.pose().scale(x, y, 1);
        //#else
        g.pose().scale(x, y);
        //#endif
    }

    public static void clip(int left, int top, int right, int bottom) {
        g.enableScissor(left, top, right, bottom);
        //#if >=26.1.2
        scissor = new ScreenRectangle(left, top, Math.max(0, right - left), Math.max(0, bottom - top));
        //#endif
    }

    public static void endClip() {
        flush();
        g.disableScissor();
        //#if >=26.1.2
        scissor = null;
        //#endif
    }

    /** Four corners in the order top left, bottom left, bottom right, top right. */
    public static void fill(int left, int top, int right, int bottom, int topColor, int bottomColor) {
        g.fillGradient(left, top, right, bottom, topColor, bottomColor);
        flush();
    }

    public static void fill(int left, int top, int right, int bottom, int color) {
        g.fill(left, top, right, bottom, color);
        flush();
    }

    public static void text(String text, int x, int y, int color, boolean shadow) {
        //#if <=1.21.1
        g.drawString(Minecraft.getInstance().font, text, x, y, color, shadow);
        flush();
        //#else
        g.text(Minecraft.getInstance().font, text, x, y, color, shadow);
        //#endif
    }

    /** An item as an inventory slot shows it, 16 x 16, without the count. */
    public static void item(ItemStack stack, int x, int y) {
        //#if <=1.21.1
        g.renderItem(stack, x, y);
        flush();
        //#else
        g.item(stack, x, y);
        //#endif
    }

    /**
     * Quads of any shape, each corner with its own color: {@code xy} holds x,y per corner and {@code colors} one ARGB
     * per corner, for {@code corners / 4} quads. Wound the way the game's own rectangles are, or they are culled.
     */
    public static void quads(float[] xy, int[] colors, int corners) {
        if (corners < 4) return;
        float[] points = new float[corners * 2];
        int[] tints = new int[corners];
        for (int q = 0; q + 3 < corners; q += 4) {
            float area = 0;
            for (int i = 0; i < 4; i++) {
                int a = (q + i) * 2, b = (q + (i + 1) % 4) * 2;
                area += xy[a] * xy[b + 1] - xy[b] * xy[a + 1];
            }
            // The game's rectangle (top left, bottom left, bottom right, top right) has a negative area here.
            for (int i = 0; i < 4; i++) {
                int from = q + (area > 0 ? 3 - i : i);
                points[(q + i) * 2] = xy[from * 2];
                points[(q + i) * 2 + 1] = xy[from * 2 + 1];
                tints[q + i] = colors[from];
            }
        }
        //#if <=1.21.1
        final VertexConsumer consumer = g.bufferSource().getBuffer(RenderType.gui());
        final Matrix4f pose = g.pose().last().pose();
        for (int i = 0; i < corners; i++) {
            colorVertex(consumer, pose, points[i * 2], points[i * 2 + 1], tints[i]);
        }
        flush();
        //#else
        submit(new Shape(new Matrix3x2f(g.pose()), points, tints, null, TextureSetup.noTexture(), scissor,
            bounds(points)));
        //#endif
    }

    /** A rectangle of a texture, with its corners in 0..1 texture space, multiplied by {@code color}. */
    public static void texture(ResourceLocation texture, float x, float y, float width, float height, float u0,
        float v0, float u1, float v1, int color) {
        //#if <=1.20.1
        flush();
        RenderSystem.setShaderTexture(0, texture.game());
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.enableBlend();
        final Matrix4f pose = g.pose().last().pose();
        final BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        textureVertex(buffer, pose, x, y, u0, v0, color);
        textureVertex(buffer, pose, x, y + height, u0, v1, color);
        textureVertex(buffer, pose, x + width, y + height, u1, v1, color);
        textureVertex(buffer, pose, x + width, y, u1, v0, color);
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.disableBlend();
        //#elif <=1.21.1
        flush();
        RenderSystem.setShaderTexture(0, texture.game());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        final Matrix4f pose = g.pose().last().pose();
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
            DefaultVertexFormat.POSITION_TEX_COLOR);
        buffer.addVertex(pose, x, y, 0).setUv(u0, v0).setColor(color);
        buffer.addVertex(pose, x, y + height, 0).setUv(u0, v1).setColor(color);
        buffer.addVertex(pose, x + width, y + height, 0).setUv(u1, v1).setColor(color);
        buffer.addVertex(pose, x + width, y, 0).setUv(u1, v0).setColor(color);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.disableBlend();
        //#else
        final var loaded = Minecraft.getInstance().getTextureManager().getTexture(texture.game());
        //#endif
        //#if >=26.4
        final TextureSetup setup = TextureSetup.singleTexture(loaded.textureView(), loaded.sampler());
        //#elif >=26.1.2
        final TextureSetup setup = TextureSetup.singleTexture(loaded.getTextureView(), loaded.getSampler());
        //#endif
        //#if >=26.1.2
        float[] points = { x, y, x, y + height, x + width, y + height, x + width, y };
        float[] uv = { u0, v0, u0, v1, u1, v1, u1, v0 };
        submit(new Shape(new Matrix3x2f(g.pose()), points, new int[] { color, color, color, color }, uv, setup,
            scissor, bounds(points)));
        //#endif
    }

    /** One of the gui atlas sprites, stretched or sliced as its own metadata says. 1.21.1 and newer. */
    //#if 1.21.1
    public static void sprite(ResourceLocation sprite, int x, int y, int width, int height) {
        flush();
        RenderSystem.enableBlend();
        g.blitSprite(sprite.game(), x, y, width, height);
        flush();
    }
    //#elif 26.1.2 26.2 26.3
    public static void sprite(ResourceLocation sprite, int x, int y, int width, int height) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite.game(), x, y, width, height);
    }
    //#elif >=26.4
    public static void sprite(ResourceLocation sprite, int x, int y, int width, int height) {
        g.blitSprite(GuiPipeline.TEXTURED, sprite.game(), x, y, width, height);
    }
    //#endif

    //#if <=1.20.1
    private static void colorVertex(VertexConsumer consumer, Matrix4f pose, float x, float y, int color) {
        consumer.vertex(pose, x, y, 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24)
            .endVertex();
    }

    private static void textureVertex(BufferBuilder buffer, Matrix4f pose, float x, float y, float u, float v,
        int color) {
        buffer.vertex(pose, x, y, 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).uv(u, v)
            .endVertex();
    }
    //#elif <=1.21.1
    private static void colorVertex(VertexConsumer consumer, Matrix4f pose, float x, float y, int color) {
        consumer.addVertex(pose, x, y, 0).setColor(color);
    }
    //#else
    private static ScreenRectangle bounds(float[] points) {
        float left = points[0], top = points[1], right = points[0], bottom = points[1];
        for (int i = 2; i + 1 < points.length; i += 2) {
            left = Math.min(left, points[i]);
            right = Math.max(right, points[i]);
            top = Math.min(top, points[i + 1]);
            bottom = Math.max(bottom, points[i + 1]);
        }
        int x = (int) Math.floor(left);
        int y = (int) Math.floor(top);
        return new ScreenRectangle(x, y, (int) Math.ceil(right) - x, (int) Math.ceil(bottom) - y)
            .transformMaxBounds(g.pose());
    }

    private static void submit(Shape shape) {
        renderState.addGuiElement(shape);
    }

    /**
     * A whole set of quads as one element: the game places every element against every other one it overlaps, so a
     * ring submitted quad by quad would cost far more than it draws.
     */
    private record Shape(Matrix3x2f pose, float[] points, int[] colors, float[] uv, TextureSetup textureSetup,
        ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (int i = 0; i < colors.length; i++) {
                consumer.addVertexWith2DPose(pose, points[i * 2], points[i * 2 + 1]);
                if (uv != null) consumer.setUv(uv[i * 2], uv[i * 2 + 1]);
                consumer.setColor(colors[i]);
            }
        }

        //#endif
        //#if >=26.4
        @Override
        public GuiPipeline pipeline() {
            return uv != null ? GuiPipeline.TEXTURED : GuiPipeline.DEFAULT;
        }
        //#elif >=26.1.2
        @Override
        public RenderPipeline pipeline() {
            return uv != null ? RenderPipelines.GUI_TEXTURED : RenderPipelines.GUI;
        }
        //#endif
        //#if >=26.1.2
    }
    //#endif
}
