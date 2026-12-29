package storm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import java.util.Random;

/** Своё небо: градиент и облака из шума, солнце или луна, звёзды, радуга, птицы, снег. */
class Sky {
    static double hash(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return (n >>> 8 & 0xFFFF) / 65535.0;
    }

    static double noise(double x, double y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = hash(ix, iy) + (hash(ix + 1, iy) - hash(ix, iy)) * fx;
        double b = hash(ix, iy + 1) + (hash(ix + 1, iy + 1) - hash(ix, iy + 1)) * fx;
        return a + (b - a) * fy;
    }

    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= (int) ((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return out;
    }

    static Vec3d dir(double az, double el) {
        return new Vec3d(Math.cos(az) * Math.cos(el), Math.sin(el), Math.sin(az) * Math.cos(el));
    }

    static void tri(Vec3d a, Vec3d b, Vec3d c, int col) {
        Visuals.quad(a, col, b, col, c, col, c, col);
    }

    /** Чайка: тело, голова, клюв, хвост и крылья из двух частей с тёмными кончиками. */
    static void bird(Vec3d p, Vec3d f, Vec3d s, double k, double flap, boolean night) {
        int body = night ? 0xFF8F9BB8 : 0xFFF7F9FC, wing = night ? 0xFF6D7894 : 0xFFD5DEE9;
        int tip = night ? 0xFF2A3045 : 0xFF3D4756, beak = 0xFFF2A531;
        Vec3d u = new Vec3d(0, 1, 0);
        Vec3d nose = p.add(f.multiply(1.1 * k)), tail = p.add(f.multiply(-1.0 * k));
        tri(nose, p.add(u.multiply(0.28 * k)), tail, body);
        tri(nose, p.add(u.multiply(-0.3 * k)), tail, wing);
        tri(nose, p.add(s.multiply(0.25 * k)), tail, body);
        tri(nose, p.add(s.multiply(-0.25 * k)), tail, body);
        tri(nose.add(f.multiply(0.35 * k)), nose.add(u.multiply(0.1 * k)), nose.add(u.multiply(-0.1 * k)), beak);
        tri(tail, tail.add(f.multiply(-0.6 * k)).add(s.multiply(0.4 * k)), tail.add(f.multiply(-0.6 * k)).add(s.multiply(-0.4 * k)), wing);
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3d front = p.add(f.multiply(0.45 * k)), back = p.add(f.multiply(-0.3 * k));
            Vec3d out = s.multiply(sign * 1.4 * k).add(u.multiply(flap * 0.7 * k));
            Vec3d midF = front.add(out), midB = back.add(out);
            Vec3d end = p.add(s.multiply(sign * 3.0 * k)).add(u.multiply(flap * 1.5 * k)).add(f.multiply(-0.5 * k));
            Visuals.quad(front, body, midF, body, midB, wing, back, wing);
            tri(midF, end, midB, wing);
            tri(midF.add(end.subtract(midF).multiply(0.6)), end, midB.add(end.subtract(midB).multiply(0.6)), tip);
        }
    }

    /** Осенью листья, весной лепестки, летом бабочки. */
    static void season(int mode, Random r, long now) {
        int[][] colors = {{0xFFE23A, 0xFF8A2A, 0x35C8FF}, {}, {0xD9481F, 0xF08A1D, 0xF2C230}, {0xFFB7D5, 0xFF92C2, 0xFFE3EF}};
        for (int i = 0; i < (mode == 0 ? 24 : 260); i++) {
            double x = r.nextDouble() * 30 + Math.sin(now / 900.0 + i) * (mode == 0 ? 2 : 0.8), y = r.nextDouble() * 16;
            double z = r.nextDouble() * 30 + Math.cos(now / 1100.0 + i) * (mode == 0 ? 2 : 0.5);
            double fall = mode == 0 ? Math.sin(now / 600.0 + i) * 0.5 : -now / (mode == 2 ? 1100.0 : 1600.0);
            Vec3d p = Fx.cam.add(Fx.mod(x - Fx.cam.x, 30) - 15, mode == 0 ? y * 0.2 - 0.8 : Fx.mod(y + fall - Fx.cam.y, 16) - 6,
                    Fx.mod(z - Fx.cam.z, 30) - 15);
            if (p.squaredDistanceTo(Fx.cam) < 4) continue;
            int col = 0xF0000000 | colors[mode][i % 3];
            double a = now / 500.0 + i, size = mode == 2 ? 0.11 : 0.08;
            if (mode == 0) { // два крыла машут
                double flap = Math.abs(Math.sin(now / 90.0 + i)) * 0.1 + 0.02;
                tri(p, p.add(-flap, 0.09, 0.05), p.add(-flap, -0.05, -0.03), col);
                tri(p, p.add(flap, 0.09, 0.05), p.add(flap, -0.05, -0.03), col);
            } else {
                Vec3d u = new Vec3d(Math.cos(a) * size, Math.sin(a) * size, 0), v = new Vec3d(0, Math.sin(a) * size, Math.cos(a) * size);
                Visuals.quad(p.add(u), col, p.add(v.multiply(0.6)), col, p.subtract(u), col, p.subtract(v.multiply(0.6)), col);
            }
        }
    }

    static void render(int mode) {
        boolean night = mode == 1;
        int[] low = {0xBFE9FF, 0x25365C, 0xFFB46A, 0xFFDDE8}, high = {0x1E7BFF, 0x050818, 0x6A5A9E, 0x6FAEF0};
        long now = System.currentTimeMillis();
        double R = MinecraftClient.getInstance().options.getClampedViewDistance() * 32, drift = now % 10000000 / 40000.0;
        int cols = 96, rows = 36;
        Vec3d[][] pos = new Vec3d[cols + 1][rows + 1];
        int[][] color = new int[cols + 1][rows + 1];
        for (int i = 0; i <= cols; i++)
            for (int j = 0; j <= rows; j++) {
                Vec3d d = dir(i % cols * Math.PI * 2 / cols, -0.35 + j * (Math.PI / 2 + 0.35) / rows);
                pos[i][j] = Fx.cam.add(d.multiply(R));
                double up = Math.max(0, d.y);
                int sky = mix(low[mode], high[mode], Math.sqrt(up));
                double u = d.x / (up + 0.18) * 1.3 + drift, v = d.z / (up + 0.18) * 1.3;
                double n = 0, amp = 0.5;
                for (int o = 0; o < 5; o++, amp *= 0.5) n += amp * noise(u * (1 << o), v * (1 << o));
                double cloud = Math.max(0, Math.min(1, (n - 0.47) * 3.5)) * Math.min(1, up * 6);
                double light = (n - 0.55) * 3;
                int tone = night ? mix(0x1A2440, 0x66779F, light) : mix(mode == 2 ? 0xFFD9B0 : mode == 3 ? 0xFFF3F8 : 0xFFFFFF, mode == 2 ? 0x9A6A86 : 0xC3D2E6, light);
                color[i][j] = mix(sky, tone, cloud * 0.92);
            }
        Visuals.begin();
        for (int i = 0; i < cols; i++)
            for (int j = 0; j < rows; j++)
                Visuals.quad(pos[i][j], color[i][j], pos[i + 1][j], color[i + 1][j],
                        pos[i + 1][j + 1], color[i + 1][j + 1], pos[i][j + 1], color[i][j + 1]);
        Visuals.flush(false);

        Random r = new Random(5);
        double k = R / 130;
        Visuals.begin();
        Vec3d light = Fx.cam.add(dir(-1.2, 0.65).multiply(R * 0.98));
        Fx.glow(light, 22 * k, night ? 0x40A0C0FF : 0x70FFE9A0);
        for (int i = 0; i < 3; i++) Fx.glow(light, 6 * k, night ? 0xFFDDE8FF : 0xFFFFF6D0);
        if (night) {
            for (int i = 0; i < 260; i++) {
                Vec3d p = Fx.cam.add(dir(r.nextDouble() * 6.283, 0.15 + r.nextDouble() * 1.4).multiply(R * 0.97));
                int al = (int) (130 + 110 * Math.sin(now / 600.0 + i));
                Fx.glow(p, (0.3 + r.nextDouble() * 0.35) * k, al << 24 | 0xDDE8FF);
            }
        } else if (mode == 0) {
            int[] bands = {0xFF3030, 0xFF9A30, 0xFFE840, 0x40E060, 0x40A0FF, 0x9050FF};
            Vec3d c = Fx.cam.add(0, -15 * k, -120 * k);
            for (int b = 0; b < 6; b++)
                for (int i = 0; i < 48; i++) {
                    double a = Math.PI * i / 48, n = Math.PI * (i + 1) / 48, o = (85 - b * 3) * k, in = o - 3 * k;
                    int col = 60 << 24 | bands[b];
                    Visuals.quad(c.add(Math.cos(a) * o, Math.sin(a) * o, 0), col, c.add(Math.cos(n) * o, Math.sin(n) * o, 0), col,
                            c.add(Math.cos(n) * in, Math.sin(n) * in, 0), col, c.add(Math.cos(a) * in, Math.sin(a) * in, 0), col);
                }
        }
        Visuals.flush(true);

        Visuals.begin();
        if (mode != 1) season(mode, r, now);
        if (night)
            for (int i = 0; i < 700; i++) {
                double x = r.nextDouble() * 30 + Math.sin(now / 900.0 + i) * 0.3, y = r.nextDouble() * 18, z = r.nextDouble() * 30;
                Vec3d p = Fx.cam.add(Fx.mod(x - Fx.cam.x, 30) - 15, Fx.mod(y - now / 700.0 - Fx.cam.y, 18) - 7,
                        Fx.mod(z - Fx.cam.z, 30) - 15);
                if (p.squaredDistanceTo(Fx.cam) > 4) Fx.glow(p, 0.05, 0xD0FFFFFF);
            }
        Visuals.flush(false);
    }
}
