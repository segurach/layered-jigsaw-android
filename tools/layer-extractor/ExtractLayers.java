import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Studio-grade 3-layer alpha extractor for Layered Jigsaw (JDK 25 single-file runnable).
 *
 * Usage:
 *   java tools/layer-extractor/ExtractLayers.java \
 *     <master.png> <no_front.png> <back_only.png> <output_dir> <prefix> \
 *     [threshold=28.0] [feather=18.0] [minRegionPx=120]
 */
public class ExtractLayers {

    private record Config(
        Path masterPath,
        Path noFrontPath,
        Path backOnlyPath,
        Path outputDir,
        String prefix,
        double threshold,
        double feather,
        int minRegionPx
    ) {}

    private record ExtractionStats(
        double opaquePercent,
        int opaquePixels
    ) {}

    public static void main(String[] args) throws IOException {
        if (args.length < 5) {
            System.err.println(
                "Usage: java ExtractLayers.java <master> <no_front> <back_only> <output_dir> <prefix> "
                    + "[threshold=28.0] [feather=18.0] [minRegionPx=120]"
            );
            System.exit(1);
        }

        var config = new Config(
            Path.of(args[0]),
            Path.of(args[1]),
            Path.of(args[2]),
            Path.of(args[3]),
            args[4],
            args.length > 5 ? Double.parseDouble(args[5]) : 28.0,
            args.length > 6 ? Double.parseDouble(args[6]) : 18.0,
            args.length > 7 ? Integer.parseInt(args[7]) : 120
        );

        Files.createDirectories(config.outputDir());

        BufferedImage master = loadArgb(config.masterPath());
        int w = master.getWidth();
        int h = master.getHeight();
        BufferedImage noFront = resizeIfNeeded(loadArgb(config.noFrontPath()), w, h);
        BufferedImage backOnly = resizeIfNeeded(loadArgb(config.backOnlyPath()), w, h);

        BufferedImage frontLayer = extractDifferenceLayer(
            master, noFront, config.threshold(), config.feather(), config.minRegionPx()
        );
        BufferedImage middleLayer = extractDifferenceLayer(
            noFront, backOnly, config.threshold(), config.feather(), config.minRegionPx()
        );

        Path backOut = config.outputDir().resolve(config.prefix() + "_back.png");
        Path middleOut = config.outputDir().resolve(config.prefix() + "_middle.png");
        Path frontOut = config.outputDir().resolve(config.prefix() + "_front.png");
        Path compositeOut = config.outputDir().resolve(config.prefix() + "_preview_composite.png");

        ImageIO.write(backOnly, "png", backOut.toFile());
        ImageIO.write(middleLayer, "png", middleOut.toFile());
        ImageIO.write(frontLayer, "png", frontOut.toFile());

        BufferedImage composite = compositeLayers(backOnly, middleLayer, frontLayer);
        ImageIO.write(composite, "png", compositeOut.toFile());

        ExtractionStats midStats = computeStats(middleLayer);
        ExtractionStats frontStats = computeStats(frontLayer);
        double mae = computeMeanAbsoluteError(master, composite);
        String themeHex = extractSoftThemeHex(backOnly);

        System.out.printf("Extracted %s (%dx%d)%n", config.prefix(), w, h);
        System.out.printf("  Back:      %s (100.0%% opaque)%n", backOut);
        System.out.printf("  Middle:    %s (%.2f%% opaque, %d px)%n", middleOut, midStats.opaquePercent(), midStats.opaquePixels());
        System.out.printf("  Front:     %s (%.2f%% opaque, %d px)%n", frontOut, frontStats.opaquePercent(), frontStats.opaquePixels());
        System.out.printf("  Composite: %s (MAE vs master = %.2f / 255)%n", compositeOut, mae);
        System.out.printf("  Suggested themeColorHex: %s%n", themeHex);
    }

    private static BufferedImage loadArgb(Path path) throws IOException {
        File file = path.toFile();
        BufferedImage loaded = ImageIO.read(file);
        if (loaded == null) {
            throw new IOException("Unable to decode image: " + path);
        }
        var argb = new BufferedImage(loaded.getWidth(), loaded.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = argb.createGraphics();
        g.drawImage(loaded, 0, 0, null);
        g.dispose();
        return argb;
    }

    private static BufferedImage resizeIfNeeded(BufferedImage src, int targetW, int targetH) {
        if (src.getWidth() == targetW && src.getHeight() == targetH) {
            return src;
        }
        var resized = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, targetW, targetH, null);
        g.dispose();
        return resized;
    }

    private static BufferedImage extractDifferenceLayer(
        BufferedImage upper,
        BufferedImage lower,
        double threshold,
        double feather,
        int minRegionPx
    ) {
        int w = upper.getWidth();
        int h = upper.getHeight();
        int total = w * h;

        int[] upperPx = upper.getRGB(0, 0, w, h, null, 0, w);
        int[] lowerPx = lower.getRGB(0, 0, w, h, null, 0, w);

        float[] rawAlpha = new float[total];
        boolean[] foreground = new boolean[total];

        double lowEdge = Math.max(0.0, threshold - feather * 0.5);
        double highEdge = threshold + feather * 0.5;
        double span = Math.max(1.0, highEdge - lowEdge);

        for (int i = 0; i < total; i++) {
            double dist = perceptualColorDistance(upperPx[i], lowerPx[i]);
            float a = (float) Math.clamp((dist - lowEdge) / span, 0.0, 1.0);
            rawAlpha[i] = a;
            foreground[i] = a >= 0.45f;
        }

        // Remove small isolated noise islands caused by AI inpainting jitter
        boolean[] cleanedMask = filterSmallComponents(foreground, w, h, minRegionPx);

        // Heal interior color-coincidence holes inside foreground objects
        boolean[] filledMask = fillInteriorHoles(cleanedMask, w, h, MAX_INTERIOR_HOLE_PX);

        // Dilate mask by 1px to preserve soft anti-aliased fringe around kept components
        boolean[] dilatedMask = dilateOnePixel(filledMask, w, h);

        // Build feathered alpha channel (3x3 box smooth on boundary)
        int[] outPx = new int[total];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                if (!dilatedMask[idx]) {
                    outPx[idx] = 0x00000000;
                    continue;
                }
                float alpha = filledMask[idx] ? 1.0f : sampleNeighborhoodAlpha(rawAlpha, dilatedMask, w, h, x, y);
                int aByte = Math.clamp(Math.round(alpha * 255f), 0, 255);
                outPx[idx] = (aByte << 24) | (upperPx[idx] & 0x00FFFFFF);
            }
        }

        var result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, w, h, outPx, 0, w);
        return result;
    }

    private static double perceptualColorDistance(int argb1, int argb2) {
        int r1 = (argb1 >> 16) & 0xFF;
        int g1 = (argb1 >> 8) & 0xFF;
        int b1 = argb1 & 0xFF;
        int r2 = (argb2 >> 16) & 0xFF;
        int g2 = (argb2 >> 8) & 0xFF;
        int b2 = argb2 & 0xFF;
        double dr = r1 - r2;
        double dg = g1 - g2;
        double db = b1 - b2;
        return Math.sqrt((2.0 * dr * dr + 4.0 * dg * dg + 3.0 * db * db) / 9.0);
    }

    private static boolean[] filterSmallComponents(boolean[] mask, int w, int h, int minSize) {
        int total = w * h;
        boolean[] visited = new boolean[total];
        boolean[] kept = new boolean[total];
        var queue = new ArrayDeque<Integer>();
        List<Integer> component = new ArrayList<>();

        for (int i = 0; i < total; i++) {
            if (!mask[i] || visited[i]) continue;
            component.clear();
            visited[i] = true;
            queue.add(i);

            while (!queue.isEmpty()) {
                int cur = queue.poll();
                component.add(cur);
                int cx = cur % w;
                int cy = cur / w;

                if (cx > 0) visitNeighbor(cur - 1, mask, visited, queue);
                if (cx + 1 < w) visitNeighbor(cur + 1, mask, visited, queue);
                if (cy > 0) visitNeighbor(cur - w, mask, visited, queue);
                if (cy + 1 < h) visitNeighbor(cur + w, mask, visited, queue);
            }

            if (component.size() >= minSize) {
                for (int px : component) {
                    kept[px] = true;
                }
            }
        }
        return kept;
    }

    private static void visitNeighbor(int idx, boolean[] mask, boolean[] visited, ArrayDeque<Integer> queue) {
        if (mask[idx] && !visited[idx]) {
            visited[idx] = true;
            queue.add(idx);
        }
    }

    private static final int MAX_INTERIOR_HOLE_PX = 4000;

    private static boolean[] fillInteriorHoles(boolean[] mask, int w, int h, int maxHolePx) {
        int total = w * h;
        boolean[] visited = new boolean[total];
        boolean[] out = mask.clone();
        var queue = new ArrayDeque<Integer>();
        List<Integer> hole = new ArrayList<>();

        for (int i = 0; i < total; i++) {
            if (mask[i] || visited[i]) continue;
            hole.clear();
            boolean touchesBorder = false;
            visited[i] = true;
            queue.add(i);

            while (!queue.isEmpty()) {
                int cur = queue.poll();
                hole.add(cur);
                int cx = cur % w;
                int cy = cur / w;
                if (cx == 0 || cx == w - 1 || cy == 0 || cy == h - 1) {
                    touchesBorder = true;
                }
                if (cx > 0 && !mask[cur - 1] && !visited[cur - 1]) {
                    visited[cur - 1] = true;
                    queue.add(cur - 1);
                }
                if (cx + 1 < w && !mask[cur + 1] && !visited[cur + 1]) {
                    visited[cur + 1] = true;
                    queue.add(cur + 1);
                }
                if (cy > 0 && !mask[cur - w] && !visited[cur - w]) {
                    visited[cur - w] = true;
                    queue.add(cur - w);
                }
                if (cy + 1 < h && !mask[cur + w] && !visited[cur + w]) {
                    visited[cur + w] = true;
                    queue.add(cur + w);
                }
            }

            if (!touchesBorder && hole.size() <= maxHolePx) {
                for (int px : hole) {
                    out[px] = true;
                }
            }
        }
        return out;
    }

    private static boolean[] dilateOnePixel(boolean[] mask, int w, int h) {
        boolean[] out = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                if (mask[idx]) {
                    out[idx] = true;
                    continue;
                }
                boolean touches = (x > 0 && mask[idx - 1])
                    || (x + 1 < w && mask[idx + 1])
                    || (y > 0 && mask[idx - w])
                    || (y + 1 < h && mask[idx + w]);
                out[idx] = touches;
            }
        }
        return out;
    }

    private static float sampleNeighborhoodAlpha(
        float[] rawAlpha,
        boolean[] validMask,
        int w,
        int h,
        int cx,
        int cy
    ) {
        float sum = 0f;
        int count = 0;
        for (int dy = -1; dy <= 1; dy++) {
            int ny = cy + dy;
            if (ny < 0 || ny >= h) continue;
            for (int dx = -1; dx <= 1; dx++) {
                int nx = cx + dx;
                if (nx < 0 || nx >= w) continue;
                int nIdx = ny * w + nx;
                if (validMask[nIdx]) {
                    sum += rawAlpha[nIdx];
                    count++;
                }
            }
        }
        return count == 0 ? 0f : sum / count;
    }

    private static BufferedImage compositeLayers(
        BufferedImage back,
        BufferedImage middle,
        BufferedImage front
    ) {
        var out = new BufferedImage(back.getWidth(), back.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(back, 0, 0, null);
        g.drawImage(middle, 0, 0, null);
        g.drawImage(front, 0, 0, null);
        g.dispose();
        return out;
    }

    private static ExtractionStats computeStats(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = img.getRGB(0, 0, w, h, null, 0, w);
        int opaque = 0;
        for (int argb : px) {
            if (((argb >>> 24) & 0xFF) > 25) opaque++;
        }
        return new ExtractionStats(100.0 * opaque / px.length, opaque);
    }

    private static double computeMeanAbsoluteError(BufferedImage a, BufferedImage b) {
        int w = a.getWidth();
        int h = a.getHeight();
        int[] pa = a.getRGB(0, 0, w, h, null, 0, w);
        int[] pb = b.getRGB(0, 0, w, h, null, 0, w);
        long totalDiff = 0L;
        for (int i = 0; i < pa.length; i++) {
            int dr = Math.abs(((pa[i] >> 16) & 0xFF) - ((pb[i] >> 16) & 0xFF));
            int dg = Math.abs(((pa[i] >> 8) & 0xFF) - ((pb[i] >> 8) & 0xFF));
            int db = Math.abs((pa[i] & 0xFF) - (pb[i] & 0xFF));
            totalDiff += dr + dg + db;
        }
        return totalDiff / (3.0 * pa.length);
    }

    private static String extractSoftThemeHex(BufferedImage back) {
        int w = back.getWidth();
        int h = back.getHeight();
        long sumR = 0L;
        long sumG = 0L;
        long sumB = 0L;
        int samples = 0;
        int step = Math.max(1, Math.min(w, h) / 64);
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int rgb = back.getRGB(x, y);
                sumR += (rgb >> 16) & 0xFF;
                sumG += (rgb >> 8) & 0xFF;
                sumB += rgb & 0xFF;
                samples++;
            }
        }
        // Blend 80% paper cream (#F9F7F2) + 20% artwork average for a cozy light surround
        int avgR = (int) (sumR / Math.max(1, samples));
        int avgG = (int) (sumG / Math.max(1, samples));
        int avgB = (int) (sumB / Math.max(1, samples));
        int softR = Math.clamp(Math.round(0.80f * 249 + 0.20f * avgR), 0, 255);
        int softG = Math.clamp(Math.round(0.80f * 247 + 0.20f * avgG), 0, 255);
        int softB = Math.clamp(Math.round(0.80f * 242 + 0.20f * avgB), 0, 255);
        return String.format("#%02X%02X%02X", softR, softG, softB);
    }
}
