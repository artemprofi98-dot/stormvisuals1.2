package storm;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import java.util.Random;

/** Свечения: таргет ЕСП и небо. Рисуются с аддитивным смешиванием. */
class Fx {
    static Vec3d right, up, cam;

    static void glow(Vec3d c, double rad, int col) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, b = a + Math.PI / 6;
            Visuals.quad(c, col, c.add(right.multiply(Math.cos(a) * rad)).add(up.multiply(Math.sin(a) * rad)), col & 0xFFFFFF,
                    c.add(right.multiply(Math.cos(b) * rad)).add(up.multiply(Math.sin(b) * rad)), col & 0xFFFFFF, c, col);
        }
    }

    static void beam(Vec3d a, Vec3d b, double w, int col) {
        Vec3d s = b.subtract(a).crossProduct(cam.subtract(a)).normalize().multiply(w);
        int e = col & 0xFFFFFF;
        Visuals.quad(a.add(s), e, a, col, b, col, b.add(s), e);
        Visuals.quad(a, col, a.subtract(s), e, b.subtract(s), e, b, col);
    }

    static void target(LivingEntity t, float td, int mode) {
        double time = System.currentTimeMillis() % 1000000 / 1000.0 * Storm.val("TargetESP", "Speed");
        double size = Storm.val("TargetESP", "Size"), h = t.getHeight(), w = t.getWidth();
        Vec3d base = t.getLerpedPos(td), mid = base.add(0, h * 0.55, 0);
        if (mode == 1) { // четыре светящиеся дуги, крутятся перед целью
            Vec3d c = mid.add(cam.subtract(mid).normalize().multiply(w));
            double rad = 0.4 * size * (1 + 0.08 * Math.sin(time * 4));
            for (int k = 0; k < 4; k++)
                for (int i = 0; i <= 14; i++) {
                    double a = time * 2.2 + k * Math.PI / 2 + i * 0.065;
                    Vec3d p = c.add(right.multiply(Math.cos(a) * rad)).add(up.multiply(Math.sin(a) * rad));
                    glow(p, 0.13 * size, Storm.color(k, 45));
                    glow(p, 0.055 * size, Storm.color(8, 150));
                }
        } else if (mode == 2) { // души: кометы, обвивающие цель
            for (int g = 0; g < 3; g++)
                for (int k = 0; k < 45; k++) {
                    double s = time * 3.2 - k * 0.035, an = s + g * Math.PI * 2 / 3, r = w * 1.05 * size;
                    double y = Math.sin(an + g * 2.1) * h * 0.3 + Math.sin(s * 0.6 + g) * h * 0.1;
                    Vec3d p = mid.add(Math.cos(an) * r, y, Math.sin(an) * r);
                    double fade = 1 - k / 45.0;
                    glow(p, 0.22 * size * (0.25 + 0.75 * fade), Storm.color(g, (int) (110 * fade)));
                    if (k < 3) glow(p, 0.1 * size, Storm.color(8, 140));
                }
        } else { // молнии по цели
            Random rnd = new Random(System.currentTimeMillis() / 90);
            for (int bolt = 0; bolt < 6; bolt++) {
                double a = rnd.nextDouble() * 6.283, y = rnd.nextDouble() * h;
                Vec3d prev = null;
                for (int i = 0; i <= 7; i++) {
                    double r = w * size * (0.7 + rnd.nextDouble() * 0.45);
                    Vec3d p = base.add(Math.cos(a) * r, y + (rnd.nextDouble() - 0.5) * 0.3, Math.sin(a) * r);
                    if (prev != null) {
                        beam(prev, p, 0.09, Storm.color(bolt, 130));
                        beam(prev, p, 0.018, 0xFFFFFFFF);
                    }
                    prev = p;
                    a += 0.3;
                    y += (rnd.nextDouble() - 0.5) * 0.35;
                }
            }
            glow(mid, w * size * 1.6, Storm.color(0, 45));
        }
    }

    static double mod(double a, double b) { return a - Math.floor(a / b) * b; }
}
