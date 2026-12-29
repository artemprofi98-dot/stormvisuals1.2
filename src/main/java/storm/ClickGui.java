package storm;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.function.IntConsumer;

public class ClickGui extends Screen {
    private record Hit(int x, int y, int w, int h, IntConsumer run) {}
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/configs");
    private static final String[] CATS = {"Visual", "HUD", "Utility"};
    private static final int W = 540, H = 300;
    private static String cat = "Visual";
    private static Storm.Mod sel;
    private final List<Hit> hits = new ArrayList<>();
    private String search = "", name = "";
    private int scroll, optScroll, mx, my;
    private Storm.Mod binding;
    private float k = 1;
    private int slot;
    private final long opened = System.currentTimeMillis();

    public ClickGui() { super(Text.literal("StormVisuals")); }

    private List<Storm.Mod> mods() {
        return Storm.MODS.values().stream()
                .filter(m -> !search.isEmpty() ? m.name.toLowerCase().contains(search.toLowerCase()) : m.cat.equals(cat))
                .toList();
    }

    private boolean over(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void chip(DrawContext c, int x, int y, int w, String text, boolean on, IntConsumer run) {
        Hud.round(c, x, y, w, 17, 5, on ? Storm.color(0, 140) : over(x, y, w, 17) ? 0x35FFFFFF : 0x18FFFFFF);
        Hud.str(c, text, x + (w - Hud.tw(text)) / 2, y + 5, on ? -1 : 0xFFC9C2D0);
        hits.add(new Hit(x, y, w, 17, run));
    }

    private void entry(DrawContext c, int x, int y, int w, String text, String right, boolean on, IntConsumer run) {
        if (on || over(x, y, w, 19)) Hud.round(c, x, y, w, 19, 6, on ? Storm.color(0, 90) : 0x20FFFFFF);
        Hud.str(c, text, x + 9, y + 6, on ? -1 : 0xFFC9C2D0);
        Hud.str(c, right, x + w - 8 - Hud.tw(right), y + 6, Storm.color(1, 255));
        hits.add(new Hit(x, y, w, 19, run));
    }

    @Override
    public void render(DrawContext c, int rawX, int rawY, float delta) {
        hits.clear();
        c.fill(0, 0, width, height, 0x60000000);
        if (Storm.val("ClickGUI", "Lightning") == 0) lightning(c);
        k = Math.min(1, Math.min(width / (W + 12f), height / (H + 20f)));
        mx = (int) (rawX / k);
        my = (int) (rawY / k);
        int x = (int) (width / k - W) / 2, y = (int) (height / k - H) / 2;
        c.getMatrices().push();
        c.getMatrices().scale(k, k, 1);
        float appear = Math.min(1, (System.currentTimeMillis() - opened) / 250f);
        c.getMatrices().translate(0, (1 - appear) * (1 - appear) * 30, 0);
        Hud.round(c, x, y, W, H, 14, 0xE8141019);
        int[] lights = {0xFFFF5A5A, 0xFFFFD24A, 0xFF5AE08A, 0xFF55B6FF, 0xFFFF6FC0};
        for (int i = 0; i < 36; i++) {
            int lx = x + 14 + i * 15, ly = y - 1 + (int) (Math.sin(i * 1.2) * 2);
            boolean lit = (System.currentTimeMillis() / 500 + i) % 3 != 0;
            Hud.round(c, lx, ly, 4, 5, 2, lit ? lights[i % 5] : lights[i % 5] & 0x60FFFFFF);
        }
        Hud.round(c, x + 6, y + 8, 118, H - 14, 9, 0x18FFFFFF);
        Hud.logo(c, x + 13, y + 14);
        Hud.str(c, "StormVisuals", x + 40, y + 16, -1);
        Hud.str(c, "Build #15", x + 40, y + 27, 0xFF807888);
        Hud.round(c, x + 12, y + 44, 106, 18, 6, 0x20FFFFFF);
        Hud.str(c, search.isEmpty() ? "Поиск..." : search + "_", x + 20, y + 49, search.isEmpty() ? 0xFF807888 : -1);
        Hud.str(c, "Категории", x + 16, y + 72, 0xFF807888);
        String[] tabs = {CATS[0], CATS[1], CATS[2], "cfg"};
        for (int i = 0; i < tabs.length; i++) {
            String cn = tabs[i];
            entry(c, x + 12, y + 84 + i * 22, 106, cn.equals("cfg") ? "Конфиги" : cn, "", cat.equals(cn), b -> { cat = cn; sel = null; scroll = 0; search = ""; });
        }
        entry(c, x + 12, y + 196, 106, "Редактор HUD", "", false, b -> client.setScreen(new ChatScreen("")));
        entry(c, x + 12, y + H - 64, 106, "Косметика", "", cat.equals("cos"), b -> { cat = "cos"; sel = null; search = ""; });
        Hud.round(c, x + 12, y + H - 40, 106, 30, 7, 0x22FFFFFF);
        if (client.player != null) PlayerSkinDrawer.draw(c, client.player.getSkinTextures(), x + 17, y + H - 35, 20);
        String nick = client.getSession().getUsername();
        Hud.str(c, nick.length() > 12 ? nick.substring(0, 12) : nick, x + 42, y + H - 36, -1);
        Hud.str(c, "h9lamage & trilew", x + 42, y + H - 24, 0xFF807888);
        long on = Storm.MODS.values().stream().filter(m -> m.on && !m.cat.equals("Cosmetics")).count();
        Hud.str(c, cat.equals("cfg") ? "Конфиги" : cat.equals("cos") ? "Косметика" : cat, x + 136, y + 16, -1);
        Hud.str(c, binding != null ? "Нажми клавишу (Delete — убрать бинд)" : "ЛКМ: вкл / выкл    ПКМ: настройки    [+]: бинд", x + 136, y + 28, 0xFF807888);
        String total = on + "/" + (Storm.MODS.size() - 3) + " включено";
        Hud.str(c, total, x + W - 36 - Hud.tw(total), y + 20, Storm.color(1, 255));
        chip(c, x + W - 28, y + 15, 18, "X", false, b -> close());
        Hud.round(c, x + 132, y + 40, W - 142, 1, 0, 0x30FFFFFF);
        if (cat.equals("cfg")) configs(c, x + 136, y + 50);
        else if (cat.equals("cos")) cosmetics(c, x + 132, y + 46);
        else if (sel != null) {
            chip(c, x + 136, y + 46, 54, "‹ Назад", false, b -> sel = null);
            settings(c, x + 200, y + 46);
        } else list(c, x + 132, y + 48);
        c.getMatrices().pop();
    }

    private static final Map<String, String> ABOUT = new HashMap<>();
    static {
        String text = "TargetESP:Эффект на цели;HitParticles:Частицы при ударе;JumpCircles:Круги от прыжка;Trail:След за тобой;"
                + "ChinaHat:Китайская шляпа;BlockOverlay:Подсветка блока;Sky:Своё небо;SnowWorld:Снег на блоках;HitColor:Цвет урона;"
                + "KillEffect:Эффект убийства;AspectRatio:Растяг экрана;Crosshair:Свой прицел;DamageNumbers:Цифры урона;HUD:Весь интерфейс;"
                + "Watermark:Плашка клиента;Coordinates:Координаты;FPS:Кадры в секунду;Ping:Задержка;Clock:Часы;Speed:Скорость;"
                + "Direction:Сторона света;Potions:Активные зелья;Inventory:Инвентарь;TargetHUD:Инфо о цели;Keystrokes:Нажатые клавиши;"
                + "ArrayList:Список функций;Cooldowns:Перезарядка;Armor:Броня;Food:Сытость;Light:Освещение;Biome:Биом;Day:День мира;"
                + "Memory:Память;CPS:Удары в секунду;Server:Адрес сервера;Durability:Прочность;Session:Время игры;MainMenu:Своё меню;"
                + "ItemPhysics:Предметы лежат;Zoom:Приближение;Optimisation:Буст FPS;"
                + "HitSounds:Звук удара;AutoSprint:Авто-бег;ClickGUI:Тема меню";
        for (String part : text.split(";")) ABOUT.put(part.split(":")[0], part.split(":")[1]);
    }

    private void lightning(DrawContext c) {
        Random r = new Random(System.currentTimeMillis() / 130);
        for (int bolt = 0; bolt < 4; bolt++) {
            int x = r.nextInt(Math.max(1, width));
            for (int y = 0; y < height; y += 3) {
                x += r.nextInt(9) - 4;
                c.fill(x - 2, y, x + 3, y + 3, Storm.color(0, 30));
                c.fill(x, y, x + 1, y + 3, Storm.color(2, 150));
            }
        }
    }

    private void list(DrawContext c, int x, int y) {
        var list = mods();
        scroll = Math.max(0, Math.min(scroll, (list.size() - 15) / 2));
        for (int i = scroll * 2; i < Math.min(list.size(), scroll * 2 + 16); i++) {
            var m = list.get(i);
            int rx = x + (i % 2) * 201, ry = y + (i / 2 - scroll) * 30;
            if (over(rx, ry, 197, 28)) Hud.round(c, rx, ry, 197, 28, 6, 0x20FFFFFF);
            Hud.round(c, rx + 7, ry + 11, 7, 7, 2, m.on ? Storm.color(0, 255) : 0x50FFFFFF);
            Hud.str(c, m.name, rx + 22, ry + 4, m.on ? -1 : 0xFFB5AEBC);
            Hud.str(c, ABOUT.getOrDefault(m.name, ""), rx + 22, ry + 16, 0xFF77707F);
            String key = m == binding ? "..." : m.key <= 0 ? "[+]"
                    : net.minecraft.client.util.InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString();
            if (key.length() > 5) key = key.substring(0, 5);
            Hud.str(c, key, rx + 164 - Hud.tw(key), ry + 10, m == binding ? Storm.color(0, 255) : 0xFF9A93A8);
            Hud.round(c, rx + 169, ry + 9, 22, 11, 5, m.on ? Storm.color(0, 255) : 0xFF454052);
            Hud.round(c, rx + (m.on ? 181 : 170), ry + 10, 9, 9, 4, -1);
            hits.add(new Hit(rx + 136, ry, 32, 28, b -> binding = m));
            hits.add(new Hit(rx, ry, 197, 28, b -> {
                if (b == 1) { sel = m; optScroll = 0; }
                else { m.on = !m.on; Storm.save(); }
            }));
        }
    }

    private void settings(DrawContext c, int x, int y) {
        if (sel == null) sel = Storm.MODS.values().iterator().next();
        Storm.Mod m = sel;
        Hud.round(c, x, y, W - 276, 26, 8, 0x20FFFFFF);
        Hud.str(c, m.name, x + 10, y + 10, -1);
        Hud.str(c, m.on ? "Включено" : "Выключено", x + 188, y + 10, 0xFFC9C2D0);
        Hud.round(c, x + 238, y + 7, 22, 12, 6, m.on ? Storm.color(0, 255) : 0xFF454052);
        Hud.round(c, x + (m.on ? 249 : 240), y + 8, 10, 10, 5, -1);
        hits.add(new Hit(x + 180, y, 84, 26, b -> { m.on = !m.on; Storm.save(); }));
        Hud.round(c, x, y + 30, W - 276, H - 90, 9, 0x20FFFFFF);
        optScroll = Math.max(0, Math.min(optScroll, m.opts.size() - 1));
        int ry = y + 38, bottom = y + H - 64;
        for (int i = optScroll; i < m.opts.size(); i++) {
            var o = m.opts.get(i);
            boolean chips = o.list != null && o.list.length <= 6;
            int need = chips ? 33 : o.list != null ? 22 : 24;
            if (ry + need > bottom) {
                Hud.str(c, "колёсико — ещё настройки", x + 10, bottom - 2, 0xFF807888);
                break;
            }
            Hud.str(c, o.name, x + 10, ry + (o.list != null && !chips ? 5 : 0), -1);
            if (chips) {
                int cw = (W - 296) / o.list.length;
                for (int j = 0; j < o.list.length; j++) {
                    int value = j;
                    chip(c, x + 10 + j * cw, ry + 12, cw - 3, o.list[j], (int) o.v == j, b -> { o.v = value; Storm.save(); });
                }
            } else if (o.list != null) {
                chip(c, x + 164, ry, 90, "‹ " + o.text() + " ›", false, b -> { o.change(b == 1 ? -1 : 1); Storm.save(); });
            } else {
                Hud.str(c, o.text(), x + 254 - Hud.tw(o.text()), ry, Storm.color(2, 255));
                Hud.round(c, x + 10, ry + 14, 244, 3, 1, 0x40FFFFFF);
                int fill = (int) (244 * (o.v - o.min) / (o.max - o.min));
                Hud.round(c, x + 10, ry + 14, Math.max(3, fill), 3, 1, Storm.color(0, 255));
                Hud.round(c, x + 7 + fill, ry + 12, 7, 7, 3, -1);
                hits.add(new Hit(x + 7, ry + 9, 252, 13, b -> {
                    float part = Math.max(0, Math.min(1, (mx - x - 10) / 244f));
                    o.v = o.min + Math.round(part * (o.max - o.min) / o.step) * o.step;
                    Storm.save();
                }));
            }
            ry += need;
        }
    }

    private void cosmetics(DrawContext c, int x, int y) {
        String[] tabs = {"Крылья", "Головные уборы", "Лицо"};
        int[] tx = {0, 62, 164};
        int[] tw = {58, 98, 58};
        for (int i = 0; i < 3; i++) {
            int t = i;
            chip(c, x + 4 + tx[i], y, tw[i], tabs[i], slot == i, b -> slot = t);
        }
        var mod = Storm.MODS.get(Cosmetics.TYPES[slot]);
        var item = mod.opts.get(0);
        for (int i = 0; i < Cosmetics.NAMES[slot].length; i++) {
            int rx = x + 4 + (i % 4) * 66, ry = y + 22 + (i / 4) * 45, value = i;
            boolean worn = (int) item.v == i;
            Hud.round(c, rx, ry, 63, 42, 6, worn ? Storm.color(0, 110) : over(rx, ry, 63, 42) ? 0x35FFFFFF : 0x18FFFFFF);
            Cosmetics.icon(c, slot, i, rx + 31.5f, ry + 17);
            String n = Cosmetics.NAMES[slot][i];
            Hud.str(c, n, rx + (63 - Hud.tw(n)) / 2, ry + 32, -1);
            hits.add(new Hit(rx, ry, 63, 42, b -> { item.v = value; Storm.save(); }));
        }
        int px = x + 272;
        Hud.round(c, px, y, 124, 244, 9, 0x20FFFFFF);
        var p = client.player;
        if (p == null) return;
        float body = p.bodyYaw, head = p.headYaw, yaw = p.getYaw(), pitch = p.getPitch();
        float spin = System.currentTimeMillis() % 9000 / 25f;
        p.bodyYaw = p.headYaw = spin;
        p.setYaw(spin);
        p.setPitch(0);
        InventoryScreen.drawEntity(c, px + 62, y + 130, 70, new org.joml.Vector3f(0, p.getHeight() / 2, 0),
                new org.joml.Quaternionf().rotateZ((float) Math.PI), null, p);
        p.bodyYaw = body;
        p.headYaw = head;
        p.setYaw(yaw);
        p.setPitch(pitch);
    }

    private void configs(DrawContext c, int x, int y) {
        Hud.round(c, x, y, 310, 17, 5, 0x22FFFFFF);
        Hud.str(c, name.isEmpty() ? "Напиши имя конфига..." : name + "_", x + 8, y + 5, -1);
        chip(c, x + 316, y, 80, "Сохранить", !name.isEmpty(), b -> { if (!name.isEmpty()) store(name); name = ""; });
        List<String> names;
        try (var files = Files.list(DIR)) {
            names = files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".properties"))
                    .map(n -> n.substring(0, n.length() - 11)).sorted().limit(10).toList();
        } catch (Exception e) { names = List.of(); }
        for (int i = 0; i < names.size(); i++) {
            String n = names.get(i);
            Path file = DIR.resolve(n + ".properties");
            int ry = y + 24 + i * 21;
            Hud.str(c, n, x + 8, ry + 5, -1);
            chip(c, x + 190, ry, 70, "Загрузить", false, b -> { Storm.load(file); Storm.save(); });
            chip(c, x + 264, ry, 70, "Перезапись", false, b -> store(n));
            chip(c, x + 338, ry, 58, "Удалить", false, b -> { try { Files.delete(file); } catch (Exception ignored) {} });
        }
    }

    private void store(String n) {
        try { Files.createDirectories(DIR); } catch (Exception ignored) {}
        Storm.save(DIR.resolve(n + ".properties"));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        mx = (int) (x / k);
        my = (int) (y / k);
        for (Hit h : List.copyOf(hits))
            if (over(h.x(), h.y(), h.w(), h.h())) { h.run().accept(button); return true; }
        if (button == 1) sel = null;
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double hor, double v) {
        if (sel == null) scroll -= (int) Math.signum(v);
        else optScroll -= (int) Math.signum(v);
        return true;
    }

    @Override
    public boolean charTyped(char ch, int mods) {
        if (!Character.isLetterOrDigit(ch) && ch != '_' && ch != '-') return true;
        if (cat.equals("cfg")) { if (name.length() < 20) name += ch; }
        else if (search.length() < 20) search += ch;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            binding.key = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_RIGHT_SHIFT ? 0 : key;
            binding.held = true;
            binding = null;
            Storm.save();
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (cat.equals("cfg") && !name.isEmpty()) name = name.substring(0, name.length() - 1);
            else if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean shouldPause() { return false; }
}
