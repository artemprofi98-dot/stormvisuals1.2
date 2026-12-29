package storm;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.entity.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.Vec3d;
import org.joml.*;
import java.lang.Math;
import java.util.Random;
import java.util.*;

public class Visuals {
    record Point(Vec3d pos, long time) {}
    record Spark(Vec3d pos, Vec3d vel, long time, int shape) {}
    // фигуры 5x5: по 5 бит на строку
    static final int[][] SHAPES = {{10,31,31,14,4},{4,31,14,14,17},{21,14,31,14,21},{3,6,31,12,24},{31,31,31,31,31},
        {4,14,31,14,4},{4,4,31,4,4},{14,17,17,17,14},{7,5,4,28,28},{14,21,31,14,10}};
    static final List<Point> trail = new ArrayList<>(), circles = new ArrayList<>();
    static final List<Spark> sparks = new ArrayList<>();
    static final Random rnd = new Random();
    static LivingEntity target;
    static long targetTime;
    static boolean wasOnGround;
    record Damage(Vec3d pos, String text, long time) {}
    static final List<Damage> damage = new ArrayList<>();
    static float lastHealth;
    // цифры 3x5: 0-9 и точка
    static final int[] DIGITS = {31599, 11415, 29671, 29647, 23497, 31183, 31215, 29257, 31727, 31695, 2};
    static Object world;
    static BufferBuilder buf;
    static Matrix4f mat;

    static void attack(Entity e) {
        if (!(e instanceof LivingEntity living)) return;
        if (target != living) lastHealth = living.getHealth();
        target = living;
        long now = System.currentTimeMillis();
        targetTime = now;
        if (!Storm.on("HitParticles")) return;
        Vec3d c = e.getPos().add(0, e.getHeight() * 0.6, 0);
        for (int i = 0; i < Storm.val("HitParticles", "Count"); i++)
            sparks.add(new Spark(c, new Vec3d(rnd.nextGaussian(), rnd.nextGaussian() + 1, rnd.nextGaussian()).multiply(1.2), now,
                    Storm.val("HitParticles", "Shape") >= 10 ? rnd.nextInt(10) : (int) Storm.val("HitParticles", "Shape")));
    }

    static void tick(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (mc.world != world) { world = mc.world; trail.clear(); circles.clear(); sparks.clear(); target = null; }
        var p = mc.player;
        if (p == null) return;
        if (Storm.on("Sky")) mc.world.setRainGradient(0);
        damage.removeIf(d -> now - d.time > 1000);
        if (target != null) {
            float hp = target.getHealth();
            if (hp < lastHealth && Storm.on("DamageNumbers"))
                damage.add(new Damage(target.getPos().add(rnd.nextGaussian() * 0.3, target.getHeight(), rnd.nextGaussian() * 0.3),
                        String.format(java.util.Locale.ROOT, "%.1f", lastHealth - hp), now));
            lastHealth = hp;
        }
        if (target != null && (target.getHealth() <= 0 || !target.isAlive()) && now - targetTime < 2500 && Storm.on("KillEffect")) {
            Extra.shatter(target);
            target = null;
        }
        if (target != null && (!target.isAlive() || now - targetTime > 10000)) target = null;
        if (Storm.on("JumpCircles") && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0)
            circles.add(new Point(new Vec3d(p.getX(), p.prevY + 0.02, p.getZ()), now));
        wasOnGround = p.isOnGround();
        if (Storm.on("Trail")) trail.add(new Point(p.getPos(), now));
        trail.removeIf(t -> now - t.time > Storm.val("Trail", "Length") * 1000);
        circles.removeIf(t -> now - t.time > Storm.val("JumpCircles", "Time") * 1000);
        sparks.removeIf(s -> now - s.time > 900);
    }

    static void v(Vec3d p, int color) {
        buf.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(color);
    }

    static void quad(Vec3d a, int ca, Vec3d b, int cb, Vec3d c, int cc, Vec3d d, int cd) {
        v(a, ca); v(b, cb); v(c, cc); v(d, cd);
    }

    static Vec3d around(Vec3d c, double r, int i) {
        double a = i * Math.PI / 30;
        return c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    /** Кольцо или конус из 60 сегментов между двумя окружностями. */
    static void ring(Vec3d c1, double r1, int a1, Vec3d c2, double r2, int a2) {
        for (int i = 0; i < 60; i++)
            quad(around(c1, r1, i), Storm.color(i % 30, a1), around(c1, r1, i + 1), Storm.color((i + 1) % 30, a1),
                 around(c2, r2, i + 1), Storm.color((i + 1) % 30, a2), around(c2, r2, i), Storm.color(i % 30, a2));
    }

    static boolean writeDepth;

    static void begin() {
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    static void flush(boolean additive) {
        var built = buf.endNullable();
        if (built == null) return;
        RenderSystem.enableBlend();
        if (additive) RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(writeDepth);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    static void render(WorldRenderContext ctx) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null || ctx.matrixStack() == null) return;
        float td = ctx.tickCounter().getTickDelta(true);
        long now = System.currentTimeMillis();
        Vec3d cam = ctx.camera().getPos();
        var ms = ctx.matrixStack();
        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        mat = ms.peek().getPositionMatrix();
        var rot = ctx.camera().getRotation();
        var rv3 = rot.transform(new Vector3f(1, 0, 0));
        var uv3 = rot.transform(new Vector3f(0, 1, 0));
        Fx.right = new Vec3d(rv3.x, rv3.y, rv3.z);
        Fx.up = new Vec3d(uv3.x, uv3.y, uv3.z);
        Fx.cam = cam;
        if (Storm.on("Sky")) Sky.render((int) Storm.val("Sky", "Mode"));
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        Storm.use("ChinaHat");
        if (Storm.on("ChinaHat") && !mc.options.getPerspective().isFirstPerson() && !p.isInvisible()) {
            Vec3d head = p.getLerpedPos(td).add(0, p.getHeight() + 0.02, 0);
            double hr = Storm.val("ChinaHat", "Radius");
            ring(head, hr, 140, head.add(0, Storm.val("ChinaHat", "Height"), 0), 0.001, 220);
            ring(head, hr, 255, head, hr - 0.03, 255);
        }
        Storm.use("Trail");
        float len = Storm.val("Trail", "Length") * 1000, th = Storm.val("Trail", "Height");
        if (Storm.on("Trail")) for (int i = 1; i < trail.size(); i++) {
            Point a = trail.get(i - 1), b = trail.get(i);
            if (a.pos.squaredDistanceTo(b.pos) > 16) continue;
            int ca = Storm.color(i, (int) Math.max(0, 160 * (1 - (now - a.time) / len)));
            int cb = Storm.color(i + 1, (int) Math.max(0, 160 * (1 - (now - b.time) / len)));
            quad(a.pos.add(0, 0.1, 0), ca, b.pos.add(0, 0.1, 0), cb, b.pos.add(0, 0.1 + th, 0), cb, a.pos.add(0, 0.1 + th, 0), ca);
        }
        Storm.use("JumpCircles");
        if (Storm.on("JumpCircles")) for (Point c : circles) {
            double t = Math.min(1, (now - c.time) / (Storm.val("JumpCircles", "Time") * 1000.0)), r = 0.2 + Storm.val("JumpCircles", "Radius") * (1 - Math.pow(1 - t, 3));
            int a = (int) (230 * (1 - t));
            ring(c.pos, r, a, c.pos, r - 0.25, 0);
            ring(c.pos, r, a, c.pos, r + 0.05, 0);
        }
        // только если цель реально видно: без подсветки сквозь стены
        Storm.use("TargetESP");
        if (Storm.on("TargetESP") && target != null && !target.isInvisible()) {
            int mode = (int) Storm.val("TargetESP", "Mode");
            double time = now / 1000.0 * Storm.val("TargetESP", "Speed"), size = Storm.val("TargetESP", "Size");
            double h = target.getHeight(), r = target.getWidth() * 0.9 * size;
            Vec3d base = target.getLerpedPos(td), mid = base.add(0, h * 0.55, 0);
            var q = ctx.camera().getRotation();
            var rv = q.transform(new Vector3f(1, 0, 0));
            var uv = q.transform(new Vector3f(0, 1, 0));
            Vec3d right = new Vec3d(rv.x, rv.y, rv.z), up = new Vec3d(uv.x, uv.y, uv.z);
            if (mode == 0) {
                double wave = Math.sin(time * 2);
                Vec3d c = base.add(0, h * (0.5 + 0.5 * wave), 0);
                ring(c, r, 230, c.add(0, -Math.cos(time * 2) * 0.45, 0), r, 0);
            }
        }
        Storm.use("HitParticles");
        if (!sparks.isEmpty()) {
            var q = ctx.camera().getRotation();
            var right = q.transform(new Vector3f(1, 0, 0));
            var up = q.transform(new Vector3f(0, 1, 0));
            for (Spark s : sparks) {
                double t = (now - s.time) / 1000.0;
                Vec3d c = s.pos.add(s.vel.multiply(t)).add(0, -3 * t * t, 0);
                double size = 0.03 * Storm.val("HitParticles", "Size") * Math.max(0, 1 - t / 0.9);
                Vec3d x = new Vec3d(right.x, right.y, right.z).multiply(size), y = new Vec3d(up.x, up.y, up.z).multiply(size);
                int col = Storm.color((int) (s.vel.x * 5), 255);
                for (int row = 0; row < 5; row++)
                    for (int k = 0; k < 5; k++) {
                        if ((SHAPES[s.shape][row] & (16 >> k)) == 0) continue;
                        Vec3d o = c.add(x.multiply(k - 2)).add(y.multiply(2 - row)), hx = x.multiply(0.5), hy = y.multiply(0.5);
                        quad(o.add(hx).add(hy), col, o.subtract(hx).add(hy), col, o.subtract(hx).subtract(hy), col, o.add(hx).subtract(hy), col);
                    }
            }
        }

        Storm.use("BlockOverlay");
        if (Storm.on("BlockOverlay") && mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var shape = mc.world.getBlockState(hit.getBlockPos()).getOutlineShape(mc.world, hit.getBlockPos());
            if (!shape.isEmpty()) {
                var bb = shape.getBoundingBox().offset(hit.getBlockPos()).expand(0.003);
                int col = Storm.color(0, (int) Storm.val("BlockOverlay", "Alpha"));
                Vec3d[] v = new Vec3d[8];
                for (int i = 0; i < 8; i++)
                    v[i] = new Vec3d((i & 1) == 0 ? bb.minX : bb.maxX, (i & 2) == 0 ? bb.minY : bb.maxY, (i & 4) == 0 ? bb.minZ : bb.maxZ);
                int[][] faces = {{0,1,3,2},{4,5,7,6},{0,1,5,4},{2,3,7,6},{0,2,6,4},{1,3,7,5}};
                for (int[] f : faces) quad(v[f[0]], col, v[f[1]], col, v[f[2]], col, v[f[3]], col);
            }
        }
        Storm.pick = 0;
        Storm.mix = null;

        Extra.shards();
        Storm.use("DamageNumbers");
        for (Damage d : damage) {
            double t = (now - d.time) / 1000.0, px = 0.028 * Storm.val("DamageNumbers", "Size");
            Vec3d start = d.pos.add(0, t * 0.8, 0).subtract(Fx.right.multiply(d.text.length() * 2 * px));
            int col = Storm.color(2, (int) (255 * (1 - t * t)));
            for (int n = 0; n < d.text.length(); n++) {
                char ch = d.text.charAt(n);
                int bits = DIGITS[ch == '.' ? 10 : ch - '0'];
                for (int cell = 0; cell < 15; cell++) {
                    if ((bits >> (14 - cell) & 1) == 0) continue;
                    Vec3d o = start.add(Fx.right.multiply((n * 4 + cell % 3) * px)).add(Fx.up.multiply((4 - cell / 3) * px));
                    Vec3d x = Fx.right.multiply(px), y = Fx.up.multiply(px);
                    quad(o, col, o.add(x), col, o.add(x).add(y), col, o.add(y), col);
                }
            }
        }
        flush(false);
        buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        int esp = (int) Storm.val("TargetESP", "Mode");
        if (esp > 0 && Storm.on("TargetESP") && target != null && !target.isInvisible()) {
            Storm.use("TargetESP");
            Fx.target(target, td, esp);
        }
        Storm.pick = 0;
        Storm.mix = null;
        Extra.strikes();
        flush(true);
        ms.pop();
        Soul.render(ms, cam, td);
    }
}
