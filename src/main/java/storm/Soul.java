package storm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import java.util.*;

/** Душа: настоящая модель цели, белая и полупрозрачная, улетает в небо. */
class Soul {
    record Ghost(LivingEntity e, Vec3d pos, long time) {}
    static final List<Ghost> list = new ArrayList<>();
    static final Identifier WHITE = Identifier.of("stormdlc", "textures/white.png");

    /** Всё, что рисует модель, заменяется на белый цвет с нужной прозрачностью. */
    record Tint(VertexConsumer out, int alpha) implements VertexConsumer {
        @Override public VertexConsumer vertex(float x, float y, float z) {
            out.vertex(x, y, z).color(225, 240, 255, alpha).texture(0, 0).overlay(0, 10).light(240, 240).normal(0, 1, 0);
            return this;
        }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer texture(float u, float v) { return this; }
        @Override public VertexConsumer overlay(int u, int v) { return this; }
        @Override public VertexConsumer light(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    }

    static void render(MatrixStack ms, Vec3d cam, float td) {
        long now = System.currentTimeMillis();
        list.removeIf(g -> now - g.time() > 3000);
        if (list.isEmpty()) return;
        var mc = MinecraftClient.getInstance();
        var immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        var dispatcher = mc.getEntityRenderDispatcher();
        RenderLayer layer = RenderLayer.getEntityTranslucent(WHITE);
        dispatcher.setRenderShadows(false);
        for (Ghost g : list) {
            double t = (now - g.time()) / 1000.0;
            int alpha = (int) (130 * Math.max(0, 1 - t / 3));
            var e = g.e();
            boolean invisible = e.isInvisible();
            int death = e.deathTime, hurt = e.hurtTime;
            e.setInvisible(false);
            e.deathTime = 0;
            e.hurtTime = 0;
            Vec3d p = g.pos().add(Math.sin(t * 3) * 0.15, t * t * 0.5 + t * 0.7, Math.cos(t * 3) * 0.15).subtract(cam);
            VertexConsumerProvider provider = l -> new Tint(immediate.getBuffer(layer), alpha);
            dispatcher.render(e, p.x, p.y, p.z, td, ms, provider, 0xF000F0);
            immediate.draw(layer);
            e.setInvisible(invisible);
            e.deathTime = death;
            e.hurtTime = hurt;
        }
        dispatcher.setRenderShadows(true);
    }
}
