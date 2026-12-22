import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * 2.5D Museum Cinemagraph Renderer for Layered Jigsaw (JDK 25 single-file runnable).
 * Animates Back / Middle (split into static traveler + departing train) / Front layers
 * with parallax breathing, rising steam puffs, glowing lantern flicker, and seamless looping.
 *
 * Usage:
 *   java tools/layer-extractor/AnimateMuseumScene.java \
 *     <back.png> <middle.png> <front.png> <frames_dir> [fps=30] [durationSec=6.0]
 */
public class AnimateMuseumScene {

    private record SteamPuff(
        double spawnPhase,
        double startXNorm,
        double startYNorm,
        double driftX,
        double riseY,
        double baseRadius,
        double maxAlpha
    ) {}

    private record DustMote(
        double xNorm,
        double yNorm,
        double radius,
        double phase,
        double speed
    ) {}

    public static void main(String[] args) throws IOException {
        if (args.length < 4) {
            System.err.println("Usage: java AnimateMuseumScene.java <back> <middle> <front> <frames_dir> [fps=30] [durationSec=6.0]");
            System.exit(1);
        }

        Path backPath = Path.of(args[0]);
        Path middlePath = Path.of(args[1]);
        Path frontPath = Path.of(args[2]);
        Path framesDir = Path.of(args[3]);
        int fps = args.length > 4 ? Integer.parseInt(args[4]) : 30;
        double durationSec = args.length > 5 ? Double.parseDouble(args[5]) : 6.0;

        Files.createDirectories(framesDir);

        BufferedImage back = loadArgb(backPath);
        int w = back.getWidth();
        int h = back.getHeight();
        BufferedImage middle = loadArgb(middlePath);
        BufferedImage front = loadArgb(frontPath);

        // Split Middle into static traveler (left < 27.5% width) and departing train (right >= 27.5% width)
        int splitX = (int) Math.round(w * 0.275);
        BufferedImage travelerLayer = cropRegion(middle, 0, splitX);
        BufferedImage trainLayer = cropRegion(middle, splitX, w);

        var rng = new Random(2026_03L);
        SteamPuff[] steamPuffs = createSteamPuffs(rng, 22);
        DustMote[] dustMotes = createDustMotes(rng, 28);

        int totalFrames = (int) Math.round(fps * durationSec);
        // Pre-render frame 0 for seamless crossfade at the end of the loop
        BufferedImage firstFrame = renderFrame(0, totalFrames, back, travelerLayer, trainLayer, front, steamPuffs, dustMotes);

        int crossfadeFrames = Math.max(1, (int) Math.round(fps * 0.85));
        for (int f = 0; f < totalFrames; f++) {
            BufferedImage frame = (f == 0)
                ? firstFrame
                : renderFrame(f, totalFrames, back, travelerLayer, trainLayer, front, steamPuffs, dustMotes);

            if (f >= totalFrames - crossfadeFrames) {
                float blend = (float) (f - (totalFrames - crossfadeFrames)) / crossfadeFrames;
                frame = blendImages(frame, firstFrame, smoothstep(blend));
            }

            Path out = framesDir.resolve(String.format("frame_%04d.png", f));
            ImageIO.write(frame, "png", out.toFile());
        }
        System.out.printf("Rendered %d frames (%dx%d @ %dfps) into %s%n", totalFrames, w, h, fps, framesDir);
    }

    private static BufferedImage renderFrame(
        int frameIndex,
        int totalFrames,
        BufferedImage back,
        BufferedImage traveler,
        BufferedImage train,
        BufferedImage front,
        SteamPuff[] steamPuffs,
        DustMote[] dustMotes
    ) {
        int w = back.getWidth();
        int h = back.getHeight();
        double t = (double) frameIndex / totalFrames; // [0, 1)
        double twoPi = Math.PI * 2.0;

        // Subtle cinematic breathing zoom & parallax
        double breath = Math.sin(t * twoPi);
        double backScale = 1.012 + 0.008 * breath;
        double frontScale = 1.018 + 0.014 * breath;
        double parallaxX = Math.sin(t * twoPi) * w * 0.006;

        // Train departure curve: idle 0..0.18, then smooth ease-in gliding forward along tracks (up-left perspective)
        double trainProgress = Math.clamp((t - 0.18) / 0.72, 0.0, 1.0);
        double easedDeparture = trainProgress * trainProgress * (3.0 - 2.0 * trainProgress);
        // Move slightly along the receding track angle (left & slightly up + gentle perspective shrink)
        double trainDx = -easedDeparture * w * 0.14;
        double trainDy = -easedDeparture * h * 0.022;
        double trainScale = 1.0 - easedDeparture * 0.055;
        // Subtle locomotive chug vibration once moving
        double chugVibration = trainProgress > 0.0 ? Math.sin(t * twoPi * 18.0) * 1.1 * Math.sin(trainProgress * Math.PI) : 0.0;

        var canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Background layer with gentle breath zoom
        drawScaledCentered(g, back, backScale, -parallaxX * 0.4, 0.0);

        // 2. Animated warm steam puffs rising from locomotive chimney (tracks locomotive movement)
        drawSteamPuffs(g, w, h, t, trainDx, trainDy, steamPuffs);

        // 3. Static traveler standing on the platform
        drawScaledCentered(g, traveler, backScale, -parallaxX * 0.2, 0.0);

        // 4. Departing vintage steam train
        AffineTransform oldTx = g.getTransform();
        g.translate(w * 0.5 + trainDx - parallaxX * 0.2, h * 0.5 + trainDy + chugVibration);
        g.scale(backScale * trainScale, backScale * trainScale);
        g.translate(-w * 0.5, -h * 0.5);
        g.drawImage(train, 0, 0, null);
        g.setTransform(oldTx);

        // 5. Golden twilight dust motes drifting across the station
        drawDustMotes(g, w, h, t, dustMotes);

        // 6. Foreground layer (ivy, hanging lantern, wooden bench) with richer parallax
        drawScaledCentered(g, front, frontScale, parallaxX * 1.1, Math.cos(t * twoPi) * h * 0.002);

        // 7. Warm flickering lantern glow halo at top-right (~x=0.80, y=0.22)
        drawLanternGlow(g, w, h, t);

        g.dispose();
        return canvas;
    }

    private static void drawScaledCentered(
        Graphics2D g,
        BufferedImage img,
        double scale,
        double dx,
        double dy
    ) {
        int w = img.getWidth();
        int h = img.getHeight();
        AffineTransform old = g.getTransform();
        g.translate(w * 0.5 + dx, h * 0.5 + dy);
        g.scale(scale, scale);
        g.translate(-w * 0.5, -h * 0.5);
        g.drawImage(img, 0, 0, null);
        g.setTransform(old);
    }

    private static void drawSteamPuffs(
        Graphics2D g,
        int w,
        int h,
        double t,
        double trainDx,
        double trainDy,
        SteamPuff[] puffs
    ) {
        for (SteamPuff puff : puffs) {
            double life = (t + puff.spawnPhase) % 1.0;
            double px = w * puff.startXNorm + trainDx * 0.85 + life * puff.driftX * w;
            double py = h * puff.startYNorm + trainDy * 0.85 - life * puff.riseY * h;
            float radius = (float) (puff.baseRadius * (0.55 + life * 1.35));
            double fadeIn = Math.min(1.0, life / 0.22);
            double fadeOut = Math.max(0.0, 1.0 - Math.max(0.0, (life - 0.45) / 0.55));
            float alpha = (float) Math.clamp(puff.maxAlpha * fadeIn * fadeOut, 0.0, 1.0);
            if (alpha <= 0.01f || radius <= 2f) continue;

            var center = new Point2D.Float((float) px, (float) py);
            var paint = new RadialGradientPaint(
                center,
                radius,
                new float[] {0f, 0.6f, 1f},
                new Color[] {
                    new Color(252, 244, 228, Math.round(alpha * 255)),
                    new Color(245, 232, 210, Math.round(alpha * 140)),
                    new Color(245, 232, 210, 0)
                }
            );
            g.setPaint(paint);
            g.fillOval(Math.round((float) px - radius), Math.round((float) py - radius), Math.round(radius * 2), Math.round(radius * 2));
        }
    }

    private static void drawDustMotes(Graphics2D g, int w, int h, double t, DustMote[] motes) {
        double twoPi = Math.PI * 2.0;
        for (DustMote mote : motes) {
            double x = w * mote.xNorm + Math.sin(t * twoPi * mote.speed + mote.phase) * w * 0.025;
            double y = h * mote.yNorm + Math.cos(t * twoPi * mote.speed + mote.phase) * h * 0.018;
            float shimmer = (float) (0.35 + 0.65 * (0.5 + 0.5 * Math.sin(t * twoPi * 2.0 + mote.phase)));
            int alpha = Math.clamp(Math.round(shimmer * 130f), 0, 255);
            g.setColor(new Color(255, 236, 184, alpha));
            int d = Math.max(2, (int) Math.round(mote.radius * 2));
            g.fillOval((int) Math.round(x - mote.radius), (int) Math.round(y - mote.radius), d, d);
        }
    }

    private static void drawLanternGlow(Graphics2D g, int w, int h, double t) {
        double flicker = 0.88 + 0.12 * Math.sin(t * Math.PI * 10.0) * Math.cos(t * Math.PI * 6.0);
        float cx = w * 0.80f;
        float cy = h * 0.21f;
        float radius = (float) (w * 0.24 * (0.96 + 0.04 * flicker));
        int coreAlpha = Math.clamp((int) Math.round(82 * flicker), 0, 255);

        var paint = new RadialGradientPaint(
            new Point2D.Float(cx, cy),
            radius,
            new float[] {0f, 0.45f, 1f},
            new Color[] {
                new Color(255, 224, 145, coreAlpha),
                new Color(255, 195, 95, coreAlpha / 2),
                new Color(255, 195, 95, 0)
            }
        );
        g.setPaint(paint);
        g.fillOval(Math.round(cx - radius), Math.round(cy - radius), Math.round(radius * 2), Math.round(radius * 2));
    }

    private static BufferedImage cropRegion(BufferedImage src, int xStart, int xEnd) {
        int w = src.getWidth();
        int h = src.getHeight();
        var out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, xStart, 0, xEnd, h, xStart, 0, xEnd, h, null);
        g.dispose();
        return out;
    }

    private static BufferedImage blendImages(BufferedImage a, BufferedImage b, float alphaB) {
        var out = new BufferedImage(a.getWidth(), a.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(a, 0, 0, null);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alphaB, 0f, 1f)));
        g.drawImage(b, 0, 0, null);
        g.dispose();
        return out;
    }

    private static float smoothstep(float x) {
        float c = Math.clamp(x, 0f, 1f);
        return c * c * (3f - 2f * c);
    }

    private static SteamPuff[] createSteamPuffs(Random rng, int count) {
        var puffs = new SteamPuff[count];
        for (int i = 0; i < count; i++) {
            puffs[i] = new SteamPuff(
                (double) i / count,
                0.38 + rng.nextDouble() * 0.04,
                0.42 + rng.nextDouble() * 0.03,
                0.08 + rng.nextDouble() * 0.14,
                0.18 + rng.nextDouble() * 0.14,
                22.0 + rng.nextDouble() * 26.0,
                0.28 + rng.nextDouble() * 0.22
            );
        }
        return puffs;
    }

    private static DustMote[] createDustMotes(Random rng, int count) {
        var motes = new DustMote[count];
        for (int i = 0; i < count; i++) {
            motes[i] = new DustMote(
                0.08 + rng.nextDouble() * 0.84,
                0.12 + rng.nextDouble() * 0.70,
                1.4 + rng.nextDouble() * 2.2,
                rng.nextDouble() * Math.PI * 2.0,
                1.0 + rng.nextInt(2)
            );
        }
        return motes;
    }

    private static BufferedImage loadArgb(Path path) throws IOException {
        BufferedImage loaded = ImageIO.read(path.toFile());
        if (loaded == null) throw new IOException("Cannot decode: " + path);
        var argb = new BufferedImage(loaded.getWidth(), loaded.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = argb.createGraphics();
        g.drawImage(loaded, 0, 0, null);
        g.dispose();
        return argb;
    }
}
