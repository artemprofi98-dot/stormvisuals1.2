package storm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class Hud {
    static Storm.Mod drag;
    static int dx, dy, w, h;
    static final List<Long> clicks = new ArrayList<>();
    static final long START = System.currentTimeMillis();

    static int tw(String s) { return Font.width("t", s); }

    static void str(DrawContext c, String s, int x, int y, int color) { Font.draw(c, "t", s, x, y, color); }

    /** Скругление в настоящих пикселях экрана со сглаженными краями. */
    static void round(DrawContext c, int x, int y, int w, int h, int r, int col) {
        int s = (int) MinecraftClient.getInstance().getWindow().getScaleFactor();
        int X = x * s, Y = y * s, W = w * s, H = h * s, R = Math.min(r * s, Math.min(W, H) / 2);
        var m = c.getMatrices();
        m.push();
        m.scale(1f / s, 1f / s, 1);
        for (int i = 0; i < R; i++) {
            double in = R - Math.sqrt(R * R - (R - i - 0.5) * (R - i - 0.5));
            int full = (int) Math.ceil(in), edge = (int) ((col >>> 24) * (full - in)) << 24 | col & 0xFFFFFF;
            for (int yy : new int[]{Y + i, Y + H - i - 1}) {
                c.fill(X + full, yy, X + W - full, yy + 1, col);
                if (full > 0 && (edge >>> 24) > 0) {
                    c.fill(X + full - 1, yy, X + full, yy + 1, edge);
                    c.fill(X + W - full, yy, X + W - full + 1, yy + 1, edge);
                }
            }
        }
        c.fill(X, Y + R, X + W, Y + H - R, col);
        m.pop();
    }

    static void logo(DrawContext c, int x, int y) {
        var id = net.minecraft.util.Identifier.of("stormdlc", "textures/logo" + Font.scale() + ".png");
        c.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, id, x, y, 0f, 0f, 22, 22, 22, 22);
    }

    static void box(DrawContext c, int x, int y, int bw, int bh, int fill) {
        round(c, x, y, bw, bh, 5, fill);
    }

    static final int CARD = 0xE61C1418;

    static void card(DrawContext c, int x, int y, String title, List<String> rows) {
        w = Math.max(84, tw(title) + 30);
        for (String r : rows) w = Math.max(w, tw(r) + 24);
        h = 22 + rows.size() * 13;
        round(c, x, y, w, h, 6, CARD);
        str(c, title, x + 8, y + 6, -1);
        round(c, x + w - 13, y + 7, 6, 6, 3, Storm.color(0, 255));
        round(c, x + 8, y + 18, w - 16, 1, 0, 0x30FFFFFF);
        for (int i = 0; i < rows.size(); i++) {
            round(c, x + 8, y + 22 + i * 13, 2, 9, 1, Storm.color(i, 255));
            str(c, rows.get(i), x + 14, y + 22 + i * 13, -1);
        }
    }

    static void lines(DrawContext c, int x, int y, List<String> list) {
        w = 30; h = list.size() * 12 + 7;
        for (String s : list) w = Math.max(w, tw(s) + 18);
        round(c, x, y, w, h, 6, CARD);
        for (int i = 0; i < list.size(); i++) {
            round(c, x + 6, y + 5 + i * 12, 2, 9, 1, Storm.color(i, 255));
            str(c, list.get(i), x + 12, y + 5 + i * 12, -1);
        }
    }

    static float opt(String name) { return Storm.val("Crosshair", name); }

    static void rect(DrawContext c, int x, int y, int rw, int rh, int col) {
        if (opt("Outline") == 0) c.fill(x - 1, y - 1, x + rw + 1, y + rh + 1, col & 0xFF000000);
        c.fill(x, y, x + rw, y + rh, col);
    }

    static void crosshair(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        Storm.use("Crosshair");
        int alpha = (int) (opt("Alpha") * 255);
        int col = opt("OnTarget") == 1 && mc.targetedEntity != null ? alpha << 24 | 0xFF2030 : Storm.color(0, alpha);
        int style = (int) opt("Style"), size = (int) opt("Size"), th = (int) opt("Thickness"), gap = (int) opt("Gap");
        if (opt("Dynamic") == 1) gap += (int) ((1 - mc.player.getAttackCooldownProgress(0)) * 7);
        var m = c.getMatrices();
        m.push();
        m.translate(c.getScaledWindowWidth() / 2f, c.getScaledWindowHeight() / 2f, 0);
        if (opt("Spin") == 1) m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(System.currentTimeMillis() % 3600 / 10f));
        int half = th / 2;
        if (style == 0 || style == 3) {
            rect(c, -gap - size, -half, size, th, col);
            rect(c, gap + 1, -half, size, th, col);
            rect(c, -half, gap + 1, th, size, col);
            if (style == 0) rect(c, -half, -gap - size, th, size, col);
        } else if (style == 1) {
            rect(c, -size / 2, -size / 2, Math.max(1, size), Math.max(1, size), col);
        } else if (style == 2) {
            int rad = size + gap;
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24;
                c.fill((int) Math.round(Math.cos(a) * rad) - half, (int) Math.round(Math.sin(a) * rad) - half,
                        (int) Math.round(Math.cos(a) * rad) - half + th, (int) Math.round(Math.sin(a) * rad) - half + th, col);
            }
        } else {
            int rad = size + gap;
            rect(c, -rad, -rad, rad * 2, th, col);
            rect(c, -rad, rad - th, rad * 2, th, col);
            rect(c, -rad, -rad, th, rad * 2, col);
            rect(c, rad - th, -rad, th, rad * 2, col);
        }
        if (opt("Dot") == 1) rect(c, -half, -half, th, th, col);
        m.pop();
        Storm.pick = 0;
        Storm.mix = null;
    }

    static void render(DrawContext c) {
        var mc = MinecraftClient.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hudHidden) return;
        if (Storm.on("Crosshair") && mc.currentScreen == null && mc.options.getPerspective().isFirstPerson()) crosshair(c);
        if (!Storm.on("HUD")) return;
        var tr = mc.textRenderer;
        boolean chat = mc.currentScreen instanceof ChatScreen;
        var win = mc.getWindow();
        int mx = (int) (mc.mouse.getX() * c.getScaledWindowWidth() / win.getWidth());
        int my = (int) (mc.mouse.getY() * c.getScaledWindowHeight() / win.getHeight());
        boolean down = chat && GLFW.glfwGetMouseButton(win.getHandle(), 0) == GLFW.GLFW_PRESS;
        if (!down && drag != null) { drag = null; Storm.save(); }

        for (Storm.Mod m : Storm.MODS.values()) {
            if (!m.cat.equals("HUD") || m.name.equals("HUD") || !m.on) continue;
            Storm.use(m.name);
            int x = Math.max(0, Math.min(m.x, c.getScaledWindowWidth() - 30));
            int y = Math.max(0, Math.min(m.y, c.getScaledWindowHeight() - 15));
            w = 60; h = 17;
            switch (m.name) {
                case "Watermark" -> {
                    var me = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                    String[] parts = {mc.getCurrentFps() + " fps", (me == null ? 0 : me.getLatency()) + " ms", "StormVisuals"};
                    w = 30; h = 24;
                    for (String part : parts) w += tw(part) + 14;
                    round(c, x, y, w, h, 8, CARD);
                    logo(c, x + 3, y + 1);
                    int cx = x + 28;
                    for (int i = 0; i < 3; i++) {
                        round(c, cx, y + 7, 1, 10, 0, 0x40FFFFFF);
                        str(c, parts[i], cx + 7, y + 8, i == 2 ? Storm.color(1, 255) : -1);
                        cx += tw(parts[i]) + 14;
                    }
                }
                case "Cooldowns" -> {
                    List<String> list = new ArrayList<>();
                    var items = new net.minecraft.item.Item[]{net.minecraft.item.Items.ENDER_PEARL, net.minecraft.item.Items.CHORUS_FRUIT,
                            net.minecraft.item.Items.GOLDEN_APPLE, net.minecraft.item.Items.SHIELD};
                    String[] names = {"Ender Pearl", "Chorus", "Golden Apple", "Shield"};
                    for (int i = 0; i < 4; i++) {
                        float f = p.getItemCooldownManager().getCooldownProgress(new net.minecraft.item.ItemStack(items[i]), 0);
                        if (f > 0) list.add(names[i] + "   " + (int) Math.ceil(f * 100) + "%");
                    }
                    if (list.isEmpty() && chat) list.add("Ender Pearl   50%");
                    if (!list.isEmpty()) card(c, x, y, "Cooldowns", list);
                }
                case "Coordinates" -> lines(c, x, y, List.of("XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()));
                case "FPS" -> lines(c, x, y, List.of(mc.getCurrentFps() + " fps"));
                case "Ping" -> {
                    var e = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                    lines(c, x, y, List.of((e == null ? 0 : e.getLatency()) + " ms"));
                }
                case "Clock" -> lines(c, x, y, List.of(java.time.LocalTime.now().toString().substring(0, 5)));
                case "Speed" -> lines(c, x, y, List.of(String.format("%.1f b/s", Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ) * 20)));
                case "Direction" -> lines(c, x, y, List.of(p.getHorizontalFacing().asString().toUpperCase()));
                case "Potions" -> {
                    List<String> list = new ArrayList<>();
                    for (var e : p.getStatusEffects()) {
                        int s = e.getDuration() / 20;
                        list.add(Text.translatable(e.getTranslationKey()).getString() + " " + (e.getAmplifier() + 1)
                                + (s < 0 ? "" : String.format("  %d:%02d", s / 60, s % 60)));
                    }
                    if (list.isEmpty() && chat) list.add("Potions");
                    if (!list.isEmpty()) card(c, x, y, "Potions", list);
                }
                case "Inventory" -> {
                    w = 168; h = 60;
                    box(c, x, y, w, h, 0xB01A0F18);
                    for (int i = 0; i < 27; i++) {
                        var stack = p.getInventory().getStack(i + 9);
                        int sx = x + 4 + i % 9 * 18, sy = y + 4 + i / 9 * 18;
                        c.drawItem(stack, sx, sy);
                        c.drawStackOverlay(tr, stack, sx, sy);
                    }
                }
                case "TargetHUD" -> {
                    var t = Visuals.target;
                    w = 132; h = 40;
                    if (t != null && t.isInvisible()) t = null;
                    if (t == null && chat) t = p;
                    if (t == null) break;
                    round(c, x, y, w, h, 7, CARD);
                    if (t instanceof net.minecraft.client.network.AbstractClientPlayerEntity pl)
                        net.minecraft.client.gui.PlayerSkinDrawer.draw(c, pl.getSkinTextures(), x + 6, y + 6, 28);
                    else {
                        round(c, x + 6, y + 6, 28, 28, 5, 0x40FFFFFF);
                        str(c, "?", x + 20 - tw("?") / 2, y + 16, -1);
                    }
                    String name = t.getName().getString();
                    str(c, name.length() > 14 ? name.substring(0, 14) : name, x + 40, y + 8, -1);
                    String hp = String.format("%.1f", t.getHealth());
                    str(c, hp, x + w - 8 - tw(hp), y + 20, Storm.color(2, 255));
                    float f = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
                    round(c, x + 40, y + 32, 84, 3, 1, 0x40FFFFFF);
                    round(c, x + 40, y + 32, Math.max(3, (int) (84 * f)), 3, 1, Storm.color(0, 255));
                }
                case "Keystrokes" -> {
                    var o = mc.options;
                    var keys = new net.minecraft.client.option.KeyBinding[]{o.forwardKey, o.leftKey, o.backKey, o.rightKey, o.jumpKey};
                    String[] names = {"W", "A", "S", "D", "―"};
                    int[][] at = {{19, 0}, {0, 19}, {19, 19}, {38, 19}, {0, 38}};
                    w = 55; h = 55;
                    for (int i = 0; i < 5; i++) {
                        int kx = x + at[i][0], ky = y + at[i][1], kw = i == 4 ? 55 : 17;
                        box(c, kx, ky, kw, 17, keys[i].isPressed() ? Storm.color(i, 220) : 0xB01A0F18);
                        Hud.str(c, names[i], kx + kw / 2 - Hud.tw(names[i]) / 2, ky + 4, -1);
                    }
                }
                case "Armor" -> {
                    w = 76; h = 22;
                    box(c, x, y, w, h, 0xB01A0F18);
                    for (int i = 0; i < 4; i++) {
                        var st = p.getInventory().armor.get(3 - i);
                        c.drawItem(st, x + 3 + i * 18, y + 3);
                        c.drawStackOverlay(tr, st, x + 3 + i * 18, y + 3);
                    }
                }
                case "Food" -> lines(c, x, y, List.of("Food " + p.getHungerManager().getFoodLevel() + " | " + (int) p.getHungerManager().getSaturationLevel()));
                case "Light" -> lines(c, x, y, List.of("Light " + mc.world.getLightLevel(p.getBlockPos())));
                case "Biome" -> lines(c, x, y, List.of(mc.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?")));
                case "Day" -> lines(c, x, y, List.of("Day " + mc.world.getTimeOfDay() / 24000));
                case "Memory" -> {
                    var rt = Runtime.getRuntime();
                    lines(c, x, y, List.of("RAM " + (rt.totalMemory() - rt.freeMemory()) / 1048576 + " MB"));
                }
                case "CPS" -> {
                    clicks.removeIf(t -> System.currentTimeMillis() - t > 1000);
                    lines(c, x, y, List.of("Hits/s " + clicks.size()));
                }
                case "Server" -> lines(c, x, y, List.of(mc.getCurrentServerEntry() == null ? "Singleplayer" : mc.getCurrentServerEntry().address));
                case "Durability" -> {
                    var st = p.getMainHandStack();
                    lines(c, x, y, List.of(st.isDamageable() ? "Item " + (st.getMaxDamage() - st.getDamage()) : "Item -"));
                }
                case "Session" -> {
                    long s = (System.currentTimeMillis() - START) / 1000;
                    lines(c, x, y, List.of(String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)));
                }
                case "ArrayList" -> {
                    List<String> list = new ArrayList<>();
                    for (Storm.Mod o : Storm.MODS.values())
                        if (o.on && !o.cat.equals("HUD") && !o.name.equals("ClickGUI")) list.add(o.name);
                    if (!list.isEmpty()) card(c, x, y, "Modules", list);
                }
            }
            if (chat) {
                c.drawBorder(x - 1, y - 1, w + 2, h + 2, 0x90FFFFFF);
                if (down && drag == null && mx >= x && mx < x + w && my >= y && my < y + h) { drag = m; dx = mx - x; dy = my - y; }
                if (drag == m) { m.x = mx - dx; m.y = my - dy; }
            }
        }
        Storm.pick = 0;
        Storm.mix = null;
    }
}
