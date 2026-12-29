package storm;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.*;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;

public class Storm implements ClientModInitializer {
    static class Opt {
        String name; String[] list; float v, min, max, step;
        String text() { return list != null ? list[(int) v] : String.format("%.1f", v); }
        void change(int d) {
            v += d * step;
            if (v > max + 0.001f) v = min;
            if (v < min - 0.001f) v = max;
        }
    }
    static class Mod {
        String name, cat; boolean on; int x, y, key; boolean held;
        List<Opt> opts = new ArrayList<>();
        Mod num(String n, float v, float min, float max, float step) {
            Opt o = new Opt(); o.name = n; o.v = v; o.min = min; o.max = max; o.step = step; opts.add(o); return this;
        }
        Mod pick(String n, String... list) { num(n, 0, 0, list.length - 1, 1); opts.get(opts.size() - 1).list = list; return this; }
        Mod at(int px, int py) { x = px; y = py; return this; }
    }
    static final Map<String, Mod> MODS = new LinkedHashMap<>();
    static final String[] COLORS = {"Theme", "Pink", "Blue", "Green", "Purple", "Red", "Gold", "White", "Yellow", "Orange", "Cyan"};
    static final String[] EXTRA = {"None", "Pink", "Blue", "Green", "Purple", "Red", "Gold", "White", "Yellow", "Orange", "Cyan"};
    static int[] mix;
    static final int[] RGB = {0, 0xFF5FB0, 0x4FA8FF, 0x55E68A, 0xA77BFF, 0xFF4D5E, 0xFFC94D, 0xF4F4FF, 0xFFF02E, 0xFF8A1F, 0x2EF2FF};
    static int pick = 0;
    static final Path CFG = FabricLoader.getInstance().getConfigDir().resolve("stormdlc.properties");

    static Mod add(String name, String cat, boolean on) {
        Mod m = new Mod(); m.name = name; m.cat = cat; m.on = on; MODS.put(name, m);
        return m.pick("Color", COLORS);
    }
    static {
        add("TargetESP", "Visual", true).num("Size", 1, 0.5f, 2, 0.1f).num("Speed", 1, 0.5f, 3, 0.25f).pick("Mode", "Ring", "Rhombus", "Ghosts", "Lightning").pick("Color2", EXTRA).pick("Color3", EXTRA);
        add("HitParticles", "Visual", true).pick("Shape", "Heart", "Star", "Snow", "Bolt", "Square", "Diamond", "Cross", "Ring", "Note", "Skull", "Random")
                .num("Size", 1, 0.5f, 3, 0.25f).num("Count", 20, 5, 60, 5);
        add("JumpCircles", "Visual", true).num("Radius", 1.5f, 0.5f, 3, 0.25f).num("Time", 1.2f, 0.4f, 3, 0.2f);
        add("Trail", "Visual", true).num("Length", 0.8f, 0.2f, 3, 0.2f).num("Height", 0.8f, 0.1f, 1.8f, 0.1f);
        add("ChinaHat", "Visual", true).num("Radius", 0.6f, 0.3f, 1.2f, 0.1f).num("Height", 0.3f, 0.1f, 0.8f, 0.1f);
        add("BlockOverlay", "Visual", true).num("Alpha", 70, 20, 200, 10);
        add("Sky", "Visual", false).pick("Mode", "Лето", "Зима", "Осень", "Весна");
        MODS.get("Sky").opts.remove(0);
        add("SnowWorld", "Visual", false).num("Radius", 96, 32, 192, 16);
        add("HitColor", "Visual", false).num("Alpha", 0.5f, 0.1f, 0.9f, 0.1f).pick("Armor", "Off", "On");
        add("KillEffect", "Visual", true).num("Shards", 90, 30, 200, 10).pick("Mode", "Ice", "Soul", "Lightning");
        add("AspectRatio", "Visual", false).pick("Ratio", "4:3", "16:10", "16:9", "21:9", "1:1");
        add("Crosshair", "Visual", false).pick("Style", "Cross", "Dot", "Circle", "T", "Square").num("Size", 5, 1, 12, 1)
                .num("Gap", 2, 0, 8, 1).num("Thickness", 1, 1, 4, 1).pick("Dot", "Off", "On").pick("Outline", "On", "Off")
                .num("Alpha", 1, 0.2f, 1, 0.1f).pick("Dynamic", "Off", "On").pick("Spin", "Off", "On").pick("OnTarget", "Off", "Red");
        add("DamageNumbers", "Visual", true).num("Size", 1, 0.5f, 3, 0.25f);
        add("HUD", "HUD", true);
        add("Watermark", "HUD", true).at(6, 6);
        add("Coordinates", "HUD", true).at(6, 220);
        add("FPS", "HUD", false).at(6, 26);
        add("Ping", "HUD", false).at(62, 26);
        add("Clock", "HUD", false).at(118, 26);
        add("Speed", "HUD", false).at(6, 200);
        add("Direction", "HUD", false).at(6, 180);
        add("Potions", "HUD", true).at(6, 60);
        add("Inventory", "HUD", false).at(200, 180);
        add("TargetHUD", "HUD", true).at(240, 140);
        add("Keystrokes", "HUD", false).at(6, 120);
        add("ArrayList", "HUD", true).at(340, 6);
        for (String n : new String[]{"Armor", "Food", "Light", "Biome", "Day", "Memory", "CPS", "Server", "Durability", "Session"}) {
            int k = MODS.size() - 26;
            add(n, "HUD", false).at(90 + k / 6 * 90, 50 + k % 6 * 22);
        }
        add("Cooldowns", "HUD", true).at(110, 60);
        add("ItemPhysics", "Visual", false).num("Height", 0.05f, -0.2f, 0.4f, 0.05f);
        add("Zoom", "Utility", true).num("Power", 4, 2, 8, 1).key = GLFW.GLFW_KEY_C;
        add("Optimisation", "Utility", false);
        for (String n : Cosmetics.TYPES) add(n, "Cosmetics", false).num("Item", 0, 0, 16, 1);
        add("MainMenu", "Utility", true);
        add("HitSounds", "Utility", true).pick("Sound", "Orb", "Arrow", "Egg", "Crystal").num("Volume", 1, 0.2f, 2, 0.2f);
        add("AutoSprint", "Utility", false);
        add("ClickGUI", "Utility", true).pick("Theme", "Pink", "Blue", "Green", "Purple", "Red").pick("Lightning", "On", "Off");
        for (String n : new String[]{"AspectRatio", "SnowWorld", "KillEffect", "Sky", "HUD", "Inventory", "Armor", "HitSounds", "AutoSprint", "MainMenu", "ClickGUI", "Zoom", "ItemPhysics", "Optimisation", "Wings", "Hat", "Face"})
            MODS.get(n).opts.removeIf(o -> o.name.equals("Color"));
    }

    static boolean on(String m) { return MODS.get(m).on; }
    static float val(String m, String o) {
        for (Opt p : MODS.get(m).opts) if (p.name.equals(o)) return p.v;
        return 0;
    }
    static void use(String m) {
        pick = (int) val(m, "Color");
        mix = null;
        int b = (int) val(m, "Color2"), c = (int) val(m, "Color3");
        if (b == 0 && c == 0) return;
        List<Integer> list = new ArrayList<>();
        list.add(RGB[pick > 0 ? pick : 1 + (int) val("ClickGUI", "Theme")]);
        if (b > 0) list.add(RGB[b]);
        if (c > 0) list.add(RGB[c]);
        mix = list.stream().mapToInt(Integer::intValue).toArray();
    }
    public static boolean customCrosshair() { return on("Crosshair"); }

    static int color(int i, int alpha) {
        if (mix != null) {
            double ph = System.currentTimeMillis() % 6000000 / 600.0 + i * 0.2;
            int a = mix[(int) ph % mix.length], b = mix[((int) ph + 1) % mix.length];
            double f = ph - (int) ph;
            int out = alpha << 24;
            for (int s = 0; s <= 16; s += 8) out |= (int) ((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s;
            return out;
        }
        int base = RGB[pick > 0 ? pick : 1 + (int) val("ClickGUI", "Theme")];
        float t = (float) (Math.sin(System.currentTimeMillis() / 500.0 + i * 0.35) * 0.25 + 0.25);
        int r = base >> 16 & 255, g = base >> 8 & 255, b = base & 255;
        r += (int) ((255 - r) * t); g += (int) ((255 - g) * t); b += (int) ((255 - b) * t);
        return alpha << 24 | r << 16 | g << 8 | b;
    }

    public static long skyTime() {
        return on("Sky") ? new long[]{6000, 18000, 11500, 1000}[(int) val("Sky", "Mode")] : -1;
    }

    public static boolean armorHurt;
    public static boolean armorTint() { return on("HitColor") && val("HitColor", "Armor") == 1; }

    public static boolean physics() { return on("ItemPhysics"); }
    public static float itemHeight() { return val("ItemPhysics", "Height"); }

    private static float zoomNow = 1;
    public static float zoom() {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        Mod m = MODS.get("Zoom");
        boolean active = m.on && m.key > 0 && mc.currentScreen == null && InputUtil.isKeyPressed(mc.getWindow().getHandle(), m.key);
        zoomNow += ((active ? val("Zoom", "Power") : 1) - zoomNow) * 0.15f;
        return zoomNow;
    }

    static void binds(net.minecraft.client.MinecraftClient mc) {
        for (Mod m : MODS.values()) {
            boolean down = m.key > 0 && InputUtil.isKeyPressed(mc.getWindow().getHandle(), m.key);
            if (down && !m.held && mc.currentScreen == null && !m.name.equals("Zoom")) {
                m.on = !m.on;
                save();
            }
            m.held = down;
        }
    }

    private static Object[] old;
    static <E extends Enum<E>> void set(net.minecraft.client.option.SimpleOption<E> o, int i) {
        o.setValue(o.getValue().getDeclaringClass().getEnumConstants()[i]);
    }

    /** Снижает графику, пока функция включена, и возвращает как было после выключения. */
    static void optimise(net.minecraft.client.MinecraftClient mc) {
        var o = mc.options;
        if (on("Optimisation") == (old != null)) return;
        if (old == null) {
            old = new Object[]{o.getParticles().getValue().ordinal(), o.getCloudRenderMode().getValue().ordinal(),
                    o.getEntityShadows().getValue(), o.getBiomeBlendRadius().getValue()};
            set(o.getParticles(), 2);
            set(o.getCloudRenderMode(), 0);
            o.getEntityShadows().setValue(false);
            o.getBiomeBlendRadius().setValue(0);
        } else {
            set(o.getParticles(), (Integer) old[0]);
            set(o.getCloudRenderMode(), (Integer) old[1]);
            o.getEntityShadows().setValue((Boolean) old[2]);
            o.getBiomeBlendRadius().setValue((Integer) old[3]);
            old = null;
        }
    }

    public static float aspect() {
        float[] r = {4f / 3, 1.6f, 16f / 9, 21f / 9, 1};
        return on("AspectRatio") ? r[(int) val("AspectRatio", "Ratio")] : 0;
    }

    static void save() { save(CFG); }
    static void load() { load(CFG); }

    static void save(Path file) {
        Properties p = new Properties();
        for (Mod m : MODS.values()) {
            p.setProperty(m.name, m.on + "," + m.x + "," + m.y + "," + m.key);
            for (Opt o : m.opts) p.setProperty(m.name + "." + o.name, "" + o.v);
        }
        try (var out = Files.newOutputStream(file)) { p.store(out, "StormVisuals"); } catch (Exception ignored) {}
    }

    static void load(Path file) {
        Properties p = new Properties();
        try (var in = Files.newInputStream(file)) { p.load(in); } catch (Exception e) { return; }
        for (Mod m : MODS.values()) try {
            String[] s = p.getProperty(m.name, "").split(",");
            if (s.length >= 3) { if (s.length > 3) m.key = Integer.parseInt(s[3]); m.on = Boolean.parseBoolean(s[0]); m.x = Integer.parseInt(s[1]); m.y = Integer.parseInt(s[2]); }
            for (Opt o : m.opts) {
                float v = Float.parseFloat(p.getProperty(m.name + "." + o.name, "" + o.v));
                o.v = Math.max(o.min, Math.min(o.max, v));
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onInitializeClient() {
        load();
        Cosmetics.register();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "ClickGUI", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "StormVisuals"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new ClickGui());
            if (on("MainMenu") && mc.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen) mc.setScreen(new Menu());
            if (on("AutoSprint") && mc.player != null) mc.options.sprintKey.setPressed(true);
            Visuals.tick(mc);
            binds(mc);
            optimise(mc);
            Extra.snow(mc);
            Extra.hitColor(mc);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) {
                Visuals.attack(entity);
                Hud.clicks.add(System.currentTimeMillis());
                if (on("HitSounds")) {
                    SoundEvent[] s = {SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundEvents.ENTITY_ARROW_HIT_PLAYER,
                            SoundEvents.ENTITY_CHICKEN_EGG, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME};
                    player.playSound(s[(int) val("HitSounds", "Sound")], val("HitSounds", "Volume"), 1);
                }
            }
            return ActionResult.PASS;
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Visuals::render);
        HudRenderCallback.EVENT.register((ctx, tick) -> Hud.render(ctx));
    }
}
