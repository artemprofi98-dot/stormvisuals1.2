package storm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Свой шрифт: буквы заранее отрисованы под каждый масштаб и выводятся пиксель в пиксель. */
class Font {
    static final Map<String, int[]> M = new HashMap<>();
    static final String TEXT, DIGITS = "0123456789:";
    static {
        StringBuilder b = new StringBuilder();
        for (char c = 32; c < 127; c++) b.append(c);
        for (char c = 0x410; c < 0x450; c++) b.append(c);
        TEXT = b.append("Ёё‹›—―·●").toString();
        try (var in = Font.class.getResourceAsStream("/assets/stormdlc/font/metrics.txt")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] p = line.trim().split(" ");
                M.put(p[0], Arrays.stream(p, 1, p.length).mapToInt(Integer::parseInt).toArray());
            }
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    static int scale() {
        return Math.max(1, Math.min(6, (int) MinecraftClient.getInstance().getWindow().getScaleFactor()));
    }

    static int width(String kind, String s) {
        int sc = scale(), sum = 0;
        int[] m = M.get(kind + sc);
        String set = kind.equals("b") ? DIGITS : TEXT;
        for (char ch : s.toCharArray()) sum += m[4 + Math.max(0, set.indexOf(ch))];
        return (sum + sc - 1) / sc;
    }

    static void draw(DrawContext c, String kind, String s, int x, int y, int color) {
        if ((color >>> 24) < 5) return;
        int sc = scale();
        int[] m = M.get(kind + sc);
        int cw = m[0], ch = m[1], asc = m[2], rows = m[3];
        String set = kind.equals("b") ? DIGITS : TEXT;
        Identifier id = Identifier.of("stormdlc", "textures/font/" + kind + sc + ".png");
        var ms = c.getMatrices();
        ms.push();
        ms.scale(1f / sc, 1f / sc, 1);
        int pen = x * sc - 2, top = Math.round((y + 7.5f) * sc) - asc - 2;
        for (char letter : s.toCharArray()) {
            int i = Math.max(0, set.indexOf(letter));
            c.drawTexture(RenderLayer::getGuiTextured, id, pen, top, i % 16 * cw, i / 16 * ch, cw, ch, cw * 16, ch * rows, color);
            pen += m[4 + i];
        }
        ms.pop();
    }
}
