package storm;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.*;
import net.minecraft.text.*;
import net.minecraft.util.Identifier;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Menu extends Screen {
    private static final String[] TIPS = {"Одиночная игра", "Сетевая игра", "Настройки", "Выйти"};
    private static final List<Identifier> frames = new ArrayList<>();
    private static int imgW = 1920, imgH = 1080;
    private static boolean unlocked, loaded, greeted;
    private long introStart;
    private float anim = unlocked ? 1 : 0;
    private long last = System.currentTimeMillis();

    public Menu() { super(Text.literal("StormVisuals")); }

    /** Своя картинка или гифка из config/stormdlc/menu заменяет встроенный фон. */
    @Override
    protected void init() {
        if (loaded) return;
        loaded = true;
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("stormdlc/menu");
            Files.createDirectories(dir);
            Path file;
            try (var s = Files.list(dir)) {
                file = s.filter(f -> f.toString().toLowerCase().matches(".*\\.(png|jpg|jpeg|gif)")).sorted().findFirst().orElse(null);
            }
            if (file == null) return;
            try (var in = ImageIO.createImageInputStream(file.toFile())) {
                var reader = ImageIO.getImageReaders(in).next();
                reader.setInput(in);
                boolean gif = reader.getFormatName().equalsIgnoreCase("gif");
                int count = gif ? Math.min(60, reader.getNumImages(true)) : 1;
                BufferedImage canvas = null;
                for (int i = 0; i < count; i++) {
                    var part = reader.read(i);
                    if (canvas == null) canvas = new BufferedImage(part.getWidth(), part.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    int left = 0, top = 0;
                    if (gif) {
                        var node = (org.w3c.dom.Element) reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                        var d = (org.w3c.dom.Element) node.getElementsByTagName("ImageDescriptor").item(0);
                        left = Integer.parseInt(d.getAttribute("imageLeftPosition"));
                        top = Integer.parseInt(d.getAttribute("imageTopPosition"));
                    }
                    var g = canvas.createGraphics();
                    g.drawImage(part, left, top, null);
                    g.dispose();
                    var out = new ByteArrayOutputStream();
                    ImageIO.write(canvas, "png", out);
                    var id = Identifier.of("stormdlc", "user" + i);
                    client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(NativeImage.read(new ByteArrayInputStream(out.toByteArray()))));
                    frames.add(id);
                }
                imgW = canvas.getWidth();
                imgH = canvas.getHeight();
            }
        } catch (Exception e) { frames.clear(); imgW = 1920; imgH = 1080; }
    }

    private void tex(DrawContext c, Identifier id, int x, int y, int w, int h, int color) {
        c.drawTexture(RenderLayer::getGuiTextured, id, x, y, 0f, 0f, w, h, w, h, color);
    }

    private Identifier art(String name) { return Identifier.of("stormdlc", "textures/menu/" + name + ".png"); }

    private void text(DrawContext c, String str, float x, float y, String kind, int color) {
        Font.draw(c, kind, str, (int) x - Font.width(kind, str) / 2, (int) y, color);
    }

    private int bx(int i) { return width / 2 + (i * 2 - 3) * 21; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        if (!greeted) {
            if (introStart == 0) introStart = now;
            float t = (now - introStart) / 1000f;
            float fade = Math.max(0, Math.min(1, (6f - t) / 0.7f));
            int al = Math.max(5, (int) (255 * fade));
            c.fillGradient(0, 0, width, height, 0xFF6B4C86, 0xFF4A6FB5);
            Hello.draw(c, width, height * 0.46f, t / 3.8f, al);
            String nick = client.getSession().getUsername();
            int na = (int) (al * Math.max(0, Math.min(1, (t - 3.6f) / 0.8f)));
            Font.draw(c, "n", nick, width / 2 - Font.width("n", nick) / 2, (int) (height * 0.60f), na << 24 | 0xFFFFFF);
            if (t >= 6) {
                greeted = true;
                last = now;
            }
            return;
        }
        anim = Math.min(1, anim + (unlocked ? (now - last) / 600f : 0));
        last = now;
        float e = 1 - (float) Math.pow(1 - anim, 3);
        float px = (mx - width / 2f) / width, py = (my - height / 2f) / height;

        float k = Math.max((float) width / imgW, (float) height / imgH) * 1.04f;
        int w = (int) (imgW * k), h = (int) (imgH * k);
        Identifier bg = frames.isEmpty() ? art("bg") : frames.get((int) (now / 90 % frames.size()));
        tex(c, bg, (int) ((width - w) / 2 - px * 10), (int) ((height - h) / 2 - py * 8), w, h, -1);
        c.fill(0, 0, width, height, (int) (40 + e * 50) << 24);

        Random r = new Random(11);
        for (int i = 0; i < 170; i++) {
            int size = 2 + (i % 17 == 0 ? 3 : i % 3);
            double speed = 90.0 / size;
            int x = (int) Math.floorMod((long) (r.nextInt(4000) + Math.sin(now / 900.0 + i) * 9 - now / (speed * 3) - px * size * 8), (long) width + 10) - 5;
            int y = (int) Math.floorMod((long) (r.nextInt(4000) + now / speed), (long) height + 10) - 5;
            tex(c, art("circle"), x, y, size, size, (90 + size * 30) << 24 | 0xFFFFFF);
        }

        float ty = height * 0.40f - e * height * 0.22f;
        var date = LocalDateTime.now();
        text(c, date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"))), width / 2f, ty + 16, "t", -1);
        text(c, date.format(DateTimeFormatter.ofPattern("HH:mm")), width / 2f, ty, "b", -1);

        if (anim == 0) {
            int al = (int) (150 + 100 * Math.sin(now / 500.0));
            text(c, "Нажмите, чтобы разблокировать", width / 2f, height - 30, "t", al << 24 | 0xFFFFFF);
            Hud.round(c, width / 2 - 40, height - 12, 80, 3, 1, 0xC0FFFFFF);
        } else {
            int cy = height / 2 + 20 + (int) ((1 - e) * 50);
            Hud.round(c, width / 2 - 88, cy - 22, 176, 44, 22, (int) (e * 130) << 24 | 0x101018);
            for (int i = 0; i < 4; i++) {
                boolean over = Math.hypot(mx - bx(i), my - cy) < 17;
                int y = cy - (over ? 3 : 0), rad = over ? 18 : 16;
                tex(c, art("circle"), bx(i) - rad, y - rad, rad * 2, rad * 2,
                        over ? Storm.color(i, (int) (e * 220)) : (int) (e * 70) << 24 | 0xFFFFFF);
                tex(c, art("i" + i), bx(i) - 10, y - 10, 20, 20, (int) (e * 250 + 5) << 24 | 0xFFFFFF);
                if (over) text(c, TIPS[i], width / 2f, cy + 28, "t", -1);
            }
        }
        text(c, "разработано h9lamage & trilew", 80, height - 14, "t", 0xE0FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!greeted) { greeted = true; return true; }
        if (!unlocked) { unlocked = true; return true; }
        int cy = height / 2 + 20;
        for (int i = 0; i < 4; i++) {
            if (Math.hypot(mx - bx(i), my - cy) >= 18) continue;
            switch (i) {
                case 0 -> client.setScreen(new SelectWorldScreen(this));
                case 1 -> client.setScreen(new MultiplayerScreen(this));
                case 2 -> client.setScreen(new OptionsScreen(this, client.options));
                default -> client.scheduleStop();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
