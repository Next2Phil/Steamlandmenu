package de.citybuild.menu;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Durchschnittsfarben aller Blöcke aus ihren echten Bildern (auch mit Texturpaket), im Lab-Farbraum, weil der wie das Auge misst. */
final class BlockColors {
    private BlockColors() {
    }

    /** Ein Block mit seiner Farbe. rough = wie unruhig das Muster ist. */
    record Entry(Block block, ItemStack stack, String name, ResourceLocation sprite, double l, double a, double b, double rough, int rgb, boolean suggest) {
        double chroma() {
            return Math.hypot(a, b);
        }

        double dist(double l2, double a2, double b2) {
            return Math.sqrt((l - l2) * (l - l2) + (a - a2) * (a - a2) + (b - b2) * (b - b2));
        }
    }

    private static final Pattern NO = Pattern.compile("(^|_)(infested|ore|ores|spawner|shulker|command|structure|jigsaw|barrier|bedrock|portal|creative|debug|test|budding|suspicious|reinforced_deepslate|waxed)(_|$)");
    static final List<Entry> ALL = new ArrayList<>();
    private static Iterator<Block> rest;
    private static Object pack;

    /** Rechnet höchstens so viele Millisekunden weiter. Wahr, wenn alles fertig ist. */
    static boolean work(int ms) {
        Object now = Minecraft.getInstance().getModelManager().getMissingModel();
        if (pack != now) {
            // Neues Texturpaket: von vorn
            pack = now;
            ALL.clear();
            rest = BuiltInRegistries.BLOCK.iterator();
        }
        long end = System.nanoTime() + ms * 1_000_000L;
        while (rest.hasNext() && System.nanoTime() < end) {
            Block b = rest.next();
            BlockState s = b.defaultBlockState();
            if (s.getRenderShape() != RenderShape.MODEL || b.asItem() == Items.AIR || !s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                continue;
            }
            Entry e = read(b);
            if (e != null) {
                ALL.add(e);
            }
        }
        return !rest.hasNext();
    }

    static Entry read(Block b) {
        try {
            Minecraft mc = Minecraft.getInstance();
            BlockState s = b.defaultBlockState();
            BakedModel m = mc.getBlockRenderer().getBlockModel(s);
            if (m == mc.getModelManager().getMissingModel()) {
                return null;
            }
            List<BakedQuad> q = m.getQuads(s, Direction.NORTH, RandomSource.create(0));
            TextureAtlasSprite sprite = q.isEmpty() ? m.getParticleIcon() : q.get(0).getSprite();
            int tint = !q.isEmpty() && q.get(0).isTinted() ? mc.getBlockColors().getColor(s, null, null, q.get(0).getTintIndex()) : -1;
            NativeImage img = sprite.contents().getOriginalImage();
            int w = sprite.contents().width(), h = Math.min(img.getHeight(), sprite.contents().height()), step = Math.max(1, w / 16);
            double r = 0, g = 0, bl = 0, sq = 0, sum = 0;
            int n = 0, seen = 0;
            for (int x = 0; x < w; x += step) {
                for (int y = 0; y < h; y += step) {
                    int c = img.getPixelRGBA(x, y);
                    seen++;
                    if ((c >>> 24) < 128) {
                        continue;
                    }
                    // Reihenfolge im Bild: Alpha, Blau, Grün, Rot
                    double cr = linear((c & 255) * (tint >> 16 & 255) / 255.0), cg = linear((c >> 8 & 255) * (tint >> 8 & 255) / 255.0), cb = linear((c >> 16 & 255) * (tint & 255) / 255.0);
                    r += cr;
                    g += cg;
                    bl += cb;
                    double light = lab(cr, cg, cb)[0];
                    sum += light;
                    sq += light * light;
                    n++;
                }
            }
            if (n == 0) {
                return null;
            }
            r /= n;
            g /= n;
            bl /= n;
            double[] lab = lab(r, g, bl);
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
            ItemStack stack = new ItemStack(b);
            boolean ok = n > seen * 0.9 && !(b instanceof EntityBlock) && !(b instanceof FallingBlock) && !NO.matcher(id.getPath()).find();
            return new Entry(b, stack, stack.getHoverName().getString(), sprite.contents().name(), lab[0], lab[1], lab[2], Math.sqrt(Math.max(0, sq / n - sum / n * (sum / n))),
                    0xFF000000 | srgb(r) << 16 | srgb(g) << 8 | srgb(bl), ok);
        } catch (RuntimeException e) {
            // Ein fremdes Modell, das ohne Welt nicht gezeichnet werden kann
            return null;
        }
    }

    // ---- Farben --------------------------------------------------------------------------------

    private static double linear(double v) {
        v /= 255;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static int srgb(double v) {
        double s = v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
        return (int) Math.max(0, Math.min(255, Math.round(s * 255)));
    }

    private static double f(double t) {
        return t > 216.0 / 24389 ? Math.cbrt(t) : (24389.0 / 27 * t + 16) / 116;
    }

    private static double[] lab(double r, double g, double b) {
        double x = f((0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047), y = f(0.2126 * r + 0.7152 * g + 0.0722 * b), z = f((0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883);
        return new double[]{116 * y - 16, 500 * (x - y), 200 * (y - z)};
    }

    // ---- Vorschläge ----------------------------------------------------------------------------

    /** Die nächsten Blöcke zu einer Farbe. Gleich aussehende Blöcke kommen nur einmal, ruhige Muster zuerst. */
    static List<Entry> near(double l, double a, double b, double rough, int max, Set<ResourceLocation> used) {
        List<Entry> s = new ArrayList<>();
        for (Entry e : ALL) {
            if (e.suggest()) {
                s.add(e);
            }
        }
        java.util.Map<Entry, Double> d = new java.util.IdentityHashMap<>();
        s.forEach(e -> d.put(e, e.dist(l, a, b) + 0.35 * Math.max(0, e.rough() - Math.max(rough, 4))));
        s.sort(java.util.Comparator.comparingDouble(d::get));
        List<Entry> out = new ArrayList<>();
        for (Entry e : s) {
            if (out.size() >= max) {
                break;
            }
            if (used.add(e.sprite())) {
                out.add(e);
            }
        }
        return out;
    }

    /** Verlauf in Stufen zwischen zwei Farben, jede Stufe ein anderer Block. */
    static List<Entry> blend(double[] from, double[] to, double rough, int steps, Set<ResourceLocation> used) {
        List<Entry> out = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            double t = steps == 1 ? 0 : i / (double) (steps - 1);
            out.addAll(near(from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t, from[2] + (to[2] - from[2]) * t, rough, 1, used));
        }
        return out;
    }

    static Set<ResourceLocation> without(Entry... es) {
        Set<ResourceLocation> s = new HashSet<>();
        for (Entry e : es) {
            if (e != null) {
                s.add(e.sprite());
            }
        }
        return s;
    }
}
