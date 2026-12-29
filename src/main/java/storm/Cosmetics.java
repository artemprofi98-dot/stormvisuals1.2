package storm;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import java.util.*;

/** Косметика из кубиков: крылья, головные уборы и лицо. Координаты в пикселях модели, y вверх. */
class Cosmetics {
    interface Sink { void box(float x, float y, float z, float w, float h, float d, int color); }

    static final String[] TYPES = {"Wings", "Hat", "Face"};
    static final String[][] NAMES = {
        {"Нет", "Ангел", "Демон", "Аметист", "Щупальца", "Крылышки", "Инь-Ян", "Лазурь", "Монарх", "Фея", "Феникс", "Лёд", "Неон", "Мышка", "Роза", "Шарфы"},
        {"Нет", "Лягушка", "Овечка", "Курочка", "Кепка", "Панамка", "Бандана", "Новогодняя", "Наушники", "Корона", "Нимб", "Котик", "Зайка", "Рожки", "Цилиндр", "Ведьма", "Грибок"},
        {"Нет", "Очки", "Тёмные", "Круглые", "Пиксельные", "Сердечки", "Повязка", "Чёрные глаза", "Красные глаза", "Визор", "Маска", "Чёрная маска", "Румянец", "Нос клоуна", "Усы", "Монокль"}};

    // коробки: x y z ширина высота глубина цвет [s качается, p мерцает]
    private static final String[] HATS = {"",
        "-4.5 7 -4.5 9 3 9 6FCF5A;-4 10 -4 8 1 8 6FCF5A;-4 10 -5 3 3 3 6FCF5A;1 10 -5 3 3 3 6FCF5A;-3 11 -5.3 1 1.5 .5 101010;2 11 -5.3 1 1.5 .5 101010;-3 8 -4.8 1.5 1 .5 FF8FB0;1.5 8 -4.8 1.5 1 .5 FF8FB0",
        "-4.5 7 -4.5 9 3 9 F4F1EA;-3.5 10 -3.5 3 1.5 3 FFFFFF;.5 10 -2 3 1.5 3 FFFFFF;-2 10 1 3 1.5 3 FFFFFF;-6.5 6 -1 2 2 2 E8B7A8 s;4.5 6 -1 2 2 2 E8B7A8 s;-2.5 7.5 -4.8 1 1 .5 202020;1.5 7.5 -4.8 1 1 .5 202020",
        "-4.5 7 -4.5 9 3 9 FFF3B0;-1 10 -1 2 2 2 E8352E s;-1 10 -3 2 1 2 E8352E;-1.5 7.5 -6 3 1.5 1.5 FF9A1F;-1 6 -5 2 1.5 .5 E8352E;-3 8.5 -4.8 1 1 .5 202020;2 8.5 -4.8 1 1 .5 202020",
        "-4.5 7.2 -4.5 9 2.6 9 D7263D;-4 9.8 -4 8 .8 8 D7263D;-4 7.2 -8 8 .8 3.5 A81C30;-1.5 7.8 -4.8 3 1.6 .4 FFFFFF;-.5 10.6 -.5 1 .5 1 FFFFFF",
        "-4.6 7.4 -4.6 9.2 2.8 9.2 D9C7A0;-6.5 7 -6.5 13 .8 13 CBB68B;-4.8 7.8 -4.8 9.6 1 9.6 7A6A4A",
        "-4.4 6.4 -4.4 8.8 2 8.8 C4262E;-3 8.2 -3 6 .6 6 C4262E;-1 5.5 4.4 2 2 1 C4262E;-2 2.5 4.6 1.4 3.5 .8 C4262E s;.8 3 4.6 1.4 3 .8 C4262E s;-3 7 -4.6 1 1 .3 FFFFFF;2 7 -4.6 1 1 .3 FFFFFF",
        "-4.8 7 -4.8 9.6 2 9.6 F7F7F7;-4 9 -4 8 2 8 D5202E;-2.5 11 -2.5 6 1.8 6 D5202E;0 12.8 -1 5 1.6 3 D5202E;3.5 11 -.5 2 2 2 D5202E s;3.2 8.6 -1 2.8 2.8 2.8 FFFFFF s",
        "-5.6 2 -2 1.6 4 4 202028;4 2 -2 1.6 4 4 202028;-5.9 3 -1 .4 2 2 FF5FB0 p;5.5 3 -1 .4 2 2 FF5FB0 p;-5 6 -.7 1 3.5 1.4 303040;4 6 -.7 1 3.5 1.4 303040;-4.5 8.8 -.7 9 1 1.4 303040",
        "-4.3 8 -4.3 8.6 2 8.6 F2C230;-4.3 10 -4.3 1.6 2 1.6 FFD84A;2.7 10 -4.3 1.6 2 1.6 FFD84A;-.8 10 -4.3 1.6 3 1.6 FFD84A;-4.3 10 2.7 1.6 2 1.6 FFD84A;2.7 10 2.7 1.6 2 1.6 FFD84A;-.6 8.4 -4.6 1.2 1.2 .4 E0243A p",
        "-4 11.5 -4 8 .8 1.2 FFE66B p;-4 11.5 2.8 8 .8 1.2 FFE66B p;-4 11.5 -2.8 1.2 .8 5.6 FFE66B p;2.8 11.5 -2.8 1.2 .8 5.6 FFE66B p",
        "-4 8 -1 3 2 1.5 303038 s;-3.5 10 -1 2 1.2 1.5 303038 s;1 8 -1 3 2 1.5 303038 s;1.5 10 -1 2 1.2 1.5 303038 s;-3 8.5 -1.3 1 1.5 .4 FF8FB0;2 8.5 -1.3 1 1.5 .4 FF8FB0",
        "-3 8 -1 2 7 1.5 F6F6F6 s;1 8 -1 2 7 1.5 F6F6F6 s;-2.5 9 -1.3 1 5 .4 FF9EC0 s;1.5 9 -1.3 1 5 .4 FF9EC0 s",
        "-4.5 7.5 -3 2 2 2 B3121F;-5.5 9 -3 1.6 2.5 1.6 8E0E18;-5.5 11.5 -3 1 1.5 1 3A0508;2.5 7.5 -3 2 2 2 B3121F;3.9 9 -3 1.6 2.5 1.6 8E0E18;4.5 11.5 -3 1 1.5 1 3A0508",
        "-5.5 8 -5.5 11 .8 11 141418;-3.5 8.8 -3.5 7 6 7 1C1C22;-3.7 9.4 -3.7 7.4 1.2 7.4 8B1E2D",
        "-6 7.8 -6 12 .8 12 2A1840;-3.8 8.6 -3.8 7.6 2.5 7.6 3A2258;-2.6 11.1 -2.6 5.2 2.5 5.2 3A2258;-1.4 13.6 -1 3 2.5 2.6 3A2258 s;0 16 0 2 2 2 3A2258 s;-4 8.8 -4 8 1 8 F2B630",
        "-5.5 7.5 -5.5 11 3 11 D7282F;-4 10.5 -4 8 1.5 8 D7282F;-3 10 -5.7 2 1.8 .4 FFFFFF;2 8.3 -5.7 2 1.8 .4 FFFFFF;-5.7 8.3 1 .4 1.8 2 FFFFFF;0 11.9 0 2.5 .3 2.5 FFFFFF"};

    private static final String[] FACES = {"",
        "-3.8 3 -4.6 3 2.4 .4 303030;.8 3 -4.6 3 2.4 .4 303030;-3.2 3.5 -4.7 1.8 1.4 .2 BFE8FF;1.4 3.5 -4.7 1.8 1.4 .2 BFE8FF;-.8 4.3 -4.6 1.6 .5 .4 303030",
        "-4.2 3 -4.6 3.6 2.2 .4 0A0A0C;.6 3 -4.6 3.6 2.2 .4 0A0A0C;-.6 4.4 -4.6 1.2 .5 .4 0A0A0C;-3.6 4.2 -4.8 1 .5 .2 FFFFFF;1.2 4.2 -4.8 1 .5 .2 FFFFFF",
        "-3.3 2.6 -4.6 2 3 .4 D4A017;-3.8 3.1 -4.6 3 2 .4 D4A017;1.3 2.6 -4.6 2 3 .4 D4A017;.8 3.1 -4.6 3 2 .4 D4A017;-2.8 3.4 -4.8 1 1.4 .2 8FD0FF;1.8 3.4 -4.8 1 1.4 .2 8FD0FF;-.8 4 -4.6 1.6 .4 .4 D4A017",
        "-4.5 4.5 -4.6 9 1 .4 000000;-3.8 3.5 -4.6 3 1 .4 000000;.8 3.5 -4.6 3 1 .4 000000;-3 2.5 -4.6 1.5 1 .4 000000;1.6 2.5 -4.6 1.5 1 .4 000000;-3.4 4.6 -4.8 1 .6 .2 FFFFFF",
        "-3.8 4 -4.6 1.4 1.6 .4 FF2E7A p;-2.2 4 -4.6 1.4 1.6 .4 FF2E7A p;-3.2 2.8 -4.6 1.8 1.4 .4 FF2E7A p;.8 4 -4.6 1.4 1.6 .4 FF2E7A p;2.4 4 -4.6 1.4 1.6 .4 FF2E7A p;1.4 2.8 -4.6 1.8 1.4 .4 FF2E7A p",
        "-3.5 2.8 -4.6 2.8 2.6 .4 101014;-4.3 5.2 -4.4 8.6 .6 .3 101014;-.9 5.6 -4.4 5.2 .5 .3 101014",
        "-3 3 -4.3 2 2 .2 000000;1 3 -4.3 2 2 .2 000000",
        "-3 3 -4.3 2 1 .2 FF1A1A p;1 3 -4.3 2 1 .2 FF1A1A p",
        "-4.5 2.8 -4.8 9 2.2 .5 16E0E8 p;-4.6 3 -4 .5 1.8 4 303040;4.1 3 -4 .5 1.8 4 303040",
        "-3.5 .3 -4.7 7 3 .6 A9D8F0;-4.3 2.4 -4.4 8.6 .4 .3 FFFFFF;-4.3 .8 -4.4 8.6 .4 .3 FFFFFF",
        "-4.1 0 -4.6 8.2 3.4 .5 141418;-4.2 0 -4 .3 3 6 141418;3.9 0 -4 .3 3 6 141418;-2 1.4 -4.8 4 .4 .2 3A3A44",
        "-3.8 2 -4.3 2 .9 .2 FF7A9A;1.8 2 -4.3 2 .9 .2 FF7A9A",
        "-1 2 -5.6 2 2 1.6 F0262E p",
        "-2.8 1.6 -4.7 2.8 1 .5 3A2414;0 1.6 -4.7 2.8 1 .5 3A2414;-3.6 2.2 -4.7 1 1 .5 3A2414;2.6 2.2 -4.7 1 1 .5 3A2414",
        ".8 2.5 -4.6 3 .5 .4 D4A017;.8 5 -4.6 3 .5 .4 D4A017;.8 2.5 -4.6 .5 3 .4 D4A017;3.3 2.5 -4.6 .5 3 .4 D4A017;3.4 -.5 -4.5 .3 3 .3 D4A017 s"};

    private static final String[][] SHAPES = {
        {".........###", "......######", "...#########", ".###########", "############", "###########.", "##########..", "#########...", "##.###.#....", "#..##..#....", "...#........"},
        {"......#.....", ".....###....", "...######...", ".#########..", "############", "############", "####.####.##", "##...##....#", "#....#......", "............"},
        {"....####", "..######", "########", "#######.", "##.##...", "........"},
        {"......####..", "....########", "..##########", "############", "#########...", "######......", "########....", "#########...", "..#####.....", "...###......"},
        {"..........##", ".......###..", "....####....", "..#####..##.", "########....", "#######.....", "..########..", "...###......", "....##......", ".....#......"}};

    // крылья: форма, цвет у спины, цвет на концах, обводка, цвет левого крыла (-1 нет)
    private static final int[][] WINGS = {{}, {0, 0xFFFFFF, 0xD6DEEA, -1, -1}, {1, 0x3A0A10, 0x8E101C, 0x14060A, -1},
        {1, 0x8A35E0, 0xC06CFF, 0x0A0610, -1}, {}, {2, 0xFFFFFF, 0xE8ECF5, -1, -1}, {0, 0x3C3E46, 0x141418, -1, 0xF4F4F8},
        {3, 0x2FA8FF, 0x7CF0FF, 0x0A2040, -1}, {3, 0xFF9A1F, 0xFFD23A, 0x1A0C04, -1}, {3, 0xFFB7E6, 0xC79BFF, 0xFFFFFF, -1},
        {0, 0xFFD23A, 0xF0331A, -1, -1}, {4, 0xFFFFFF, 0x6FD8FF, 0x2A8FD0, -1}, {4, 0x2BFF88, 0xD4FF3A, 0x06381C, -1},
        {1, 0x2A2A32, 0x45454F, 0x101014, -1}, {2, 0xFFFFFF, 0xF01830, -1, -1}, {}};

    static int chosen(int type) { return (int) Storm.val(TYPES[type], "Item"); }

    private static int lerp(int a, int b, float t) { return Sky.mix(a, b, t); }

    static void build(int type, int i, Sink out) {
        if (i <= 0 || i >= NAMES[type].length) return;
        double time = System.currentTimeMillis() % 1000000 / 1000.0;
        if (type == 0) {
            if (i == 4 || i == 15) { // щупальца и шарфы: волнующиеся цепочки
                for (int arm = 0; arm < (i == 4 ? 6 : 4); arm++) {
                    int side = arm % 2 == 0 ? -1 : 1, row = arm / 2;
                    for (int s = 0; s < 14; s++) {
                        float size = i == 4 ? 2.6f - s * 0.14f : 2.4f;
                        float x = side * (1 + s * (1.1f + row * 0.1f)) + (float) Math.sin(time * 2 + s * 0.4 + arm) * s * 0.12f;
                        float y = (i == 4 ? 4 - row * 4 : 3 - row * 6) + (row == 0 ? 1 : -1) * s * 0.55f
                                + (float) Math.sin(time * 3 + s * 0.6 + arm * 1.7) * s * 0.16f;
                        int color = i == 4 ? lerp(0x3A1058, 0xD060FF, s / 13f) : s % 4 == 2 || s == 13 ? 0xFFF4F4F4 : 0xFFC01830;
                        out.box(x - size / 2, y - size / 2, 1 + s * 0.3f, size, size, i == 4 ? size : 1, color);
                    }
                }
                return;
            }
            int[] w = WINGS[i];
            String[] shape = SHAPES[w[0]];
            float px = w[0] == 2 ? 1.3f : 1.6f;
            for (int side = -1; side <= 1; side += 2)
                for (int r = 0; r < shape.length; r++)
                    for (int c = 0; c < shape[r].length(); c++) {
                        if (shape[r].charAt(c) != '#') continue;
                        boolean edge = r == 0 || r == shape.length - 1 || c == shape[r].length() - 1
                                || shape[r - 1].charAt(c) != '#' || shape[r + 1].charAt(c) != '#' || c > 0 && shape[r].charAt(c - 1) != '#';
                        float t = (c + r * 0.3f) / 13f;
                        int color = edge && w[3] >= 0 ? 0xFF000000 | w[3]
                                : side < 0 && w[4] >= 0 ? lerp(w[4], 0xC8CCD8, t) : lerp(w[1], w[2], t);
                        float x = side < 0 ? -1 - (c + 1) * px : 1 + c * px;
                        out.box(x, (shape.length / 2f - r) * px, (float) (c % 2) * 0.25f, px, px, 1, color);
                    }
            return;
        }
        for (String part : (type == 1 ? HATS : FACES)[i].split(";")) {
            String[] p = part.split(" ");
            float[] v = new float[6];
            for (int n = 0; n < 6; n++) v[n] = Float.parseFloat(p[n]);
            int color = 0xFF000000 | Integer.parseInt(p[6], 16);
            if (p.length > 7 && p[7].equals("s")) v[0] += (float) Math.sin(time * 3 + v[1]) * 0.45f;
            if (p.length > 7 && p[7].equals("p")) color = lerp(color, 0xFFFFFF, (float) (0.3 + 0.3 * Math.sin(time * 4)));
            out.box(v[0], v[1], v[2], v[3], v[4], v[5], color);
        }
    }

    private static final int[][] CORNERS = {{0,1,3,2},{4,6,7,5},{0,4,5,1},{2,3,7,6},{0,2,6,4},{1,5,7,3}};
    private static final int[][] NORMALS = {{0,0,-1},{0,0,1},{0,-1,0},{0,1,0},{-1,0,0},{1,0,0}};

    private static Sink mesh(MatrixStack ms, VertexConsumer out, int light) {
        return (x, y, z, w, h, d, color) -> {
            var e = ms.peek();
            for (int f = 0; f < 6; f++)
                for (int k : CORNERS[f])
                    out.vertex(e.getPositionMatrix(), (x + ((k & 1) != 0 ? w : 0)) / 16, -(y + ((k & 2) != 0 ? h : 0)) / 16,
                                    (z + ((k & 4) != 0 ? d : 0)) / 16)
                            .color(color).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light)
                            .normal(e, NORMALS[f][0], -NORMALS[f][1], NORMALS[f][2]);
        };
    }

    /** Картинка предмета для плитки в меню. */
    static void icon(DrawContext c, int type, int i, float cx, float cy) {
        List<float[]> boxes = new ArrayList<>();
        build(type, i, (x, y, z, w, h, d, color) -> boxes.add(new float[]{x, y, z, w, h, Float.intBitsToFloat(color)}));
        boxes.sort((a, b) -> Float.compare(b[2], a[2]));
        float s = type == 0 ? 1.2f : type == 1 ? 2f : 3f, mid = type == 0 ? 0 : type == 1 ? 9 : 3;
        var m = c.getMatrices();
        m.push();
        m.translate(cx, cy, 0);
        m.scale(s / 8, s / 8, 1);
        for (float[] b : boxes)
            c.fill(Math.round(b[0] * 8), Math.round(-(b[1] + b[4] - mid) * 8), Math.round((b[0] + b[3]) * 8),
                    Math.round(-(b[1] - mid) * 8), Float.floatToRawIntBits(b[5]));
        m.pop();
    }

    private static class Layer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        Layer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx) { super(ctx); }

        @Override
        public void render(MatrixStack ms, VertexConsumerProvider provider, int light, PlayerEntityRenderState state, float a, float b) {
            if (state.invisible || !state.name.equals(MinecraftClient.getInstance().getSession().getUsername())) return;
            var out = provider.getBuffer(RenderLayer.getEntityTranslucent(Soul.WHITE));
            for (int type = 1; type < 3; type++) {
                ms.push();
                getContextModel().head.rotate(ms);
                build(type, chosen(type), mesh(ms, out, light));
                ms.pop();
            }
            int wing = chosen(0);
            if (wing == 0) return;
            float flap = 0.45f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 300.0);
            for (int side = -1; side <= 1; side += 2) {
                ms.push();
                getContextModel().body.rotate(ms);
                ms.translate(0, 4 / 16f, 2.4f / 16f);
                ms.multiply(RotationAxis.POSITIVE_Y.rotation(-side * (wing == 4 || wing == 15 ? 0.1f : flap)));
                int s = side;
                Sink mesh = mesh(ms, out, light);
                build(0, wing, (x, y, z, w, h, d, color) -> {
                    if ((x + w / 2) * s > 0) mesh.box(x, y, z, w, h, d, color);
                });
                ms.pop();
            }
        }
    }

    static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new Layer(player));
        });
    }
}
