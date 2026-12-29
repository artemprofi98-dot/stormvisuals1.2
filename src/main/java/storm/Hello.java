package storm;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Рукописное приветствие, которое пишется пером. */
class Hello {
    private static final List<float[]> DOTS = new ArrayList<>();
    private static float length;

    private static void build() {
        if (!DOTS.isEmpty()) return;
        Map<Character, String[]> glyphs = new HashMap<>();
        try (var in = Hello.class.getResourceAsStream("/assets/stormdlc/glyphs.txt")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = line.split("\\|", -1);
                glyphs.put(p[0].charAt(0), new String[]{p[1].trim(), p[2].trim()});
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        float x = 0;
        for (char ch : "добро пожаловать,".toCharArray()) {
            String[] g = glyphs.get(ch);
            for (String stroke : g[1].split(";")) {
                if (stroke.isEmpty()) continue;
                String[] s = stroke.split(" ");
                float[][] p = new float[s.length + 2][];
                for (int i = 0; i < s.length; i++) {
                    String[] v = s[i].split(",");
                    p[i + 1] = new float[]{Float.parseFloat(v[0]), Float.parseFloat(v[1])};
                }
                p[0] = p[1];
                p[s.length + 1] = p[s.length];
                for (int i = 1; i < s.length; i++)
                    for (int j = 0; j < 14; j++) {
                        float t = j / 14f;
                        float[] out = new float[2];
                        for (int k = 0; k < 2; k++) {
                            float a = p[i - 1][k], b = p[i][k], c = p[i + 1][k], d = p[i + 2][k];
                            out[k] = 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
                        }
                        DOTS.add(new float[]{x + out[0], out[1]});
                    }
            }
            x += Integer.parseInt(g[0]) + 1;
        }
        length = x;
    }

    static void draw(DrawContext c, int width, float baseline, float progress, int alpha) {
        build();
        float unit = Math.min(2.4f, (width - 30) / length), left = (width - length * unit) / 2;
        int d = Math.max(3, Math.round(unit * 4));
        var id = Identifier.of("stormdlc", "textures/menu/circle.png");
        var m = c.getMatrices();
        m.push();
        m.scale(0.25f, 0.25f, 1);
        int count = (int) (DOTS.size() * Math.min(1, progress));
        for (int i = 0; i < count; i++) {
            float[] p = DOTS.get(i);
            int x = Math.round((left + p[0] * unit) * 4) - d / 2, y = Math.round((baseline - p[1] * unit) * 4) - d / 2;
            c.drawTexture(RenderLayer::getGuiTextured, id, x, y, 0f, 0f, d, d, d, d, alpha << 24 | 0xFFFFFF);
        }
        m.pop();
    }
}
