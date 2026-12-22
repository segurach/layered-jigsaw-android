import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

/**
 * Cozy procedural vintage steam-train departure SFX synthesizer (JDK 25, 44.1kHz 16-bit stereo WAV).
 * Produces a gentle nostalgic brass steam whistle + warm filtered steam hiss + accelerating chug-chug.
 *
 * Usage:
 *   java tools/layer-extractor/SynthesizeTrainDeparture.java <output.wav> [durationSec=6.0]
 */
public class SynthesizeTrainDeparture {

    private static final int SAMPLE_RATE = 44_100;
    private static final int CHANNELS = 2;

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.err.println("Usage: java SynthesizeTrainDeparture.java <output.wav> [durationSec=6.0]");
            System.exit(1);
        }
        Path outPath = Path.of(args[0]);
        double durationSec = args.length > 1 ? Double.parseDouble(args[1]) : 6.0;
        int totalSamples = (int) Math.round(SAMPLE_RATE * durationSec);

        double[] left = new double[totalSamples];
        double[] right = new double[totalSamples];
        var rng = new Random(2026_03_01L);

        // Simple 1-pole low-pass states for warm steam noise
        double lpSteamL = 0.0;
        double lpSteamR = 0.0;
        double lpChug = 0.0;
        double chugPhase = 0.0;

        for (int i = 0; i < totalSamples; i++) {
            double t = (double) i / SAMPLE_RATE;

            // 1. Warm distant dual-chime brass steam whistle (0.25s .. 1.65s)
            double whistleEnv = envelope(t, 0.25, 0.14, 0.85, 0.45);
            double vibrato = 1.0 + 0.004 * Math.sin(2.0 * Math.PI * 5.2 * t);
            double w1 = Math.sin(2.0 * Math.PI * 392.0 * vibrato * t); // G4
            double w2 = Math.sin(2.0 * Math.PI * 493.88 * vibrato * t); // B4
            double w3 = Math.sin(2.0 * Math.PI * 587.33 * vibrato * t); // D5
            double wHarm = 0.22 * Math.sin(2.0 * Math.PI * 784.0 * vibrato * t);
            double whistle = whistleEnv * 0.22 * (0.45 * w1 + 0.35 * w2 + 0.25 * w3 + wHarm);

            // 2. Soft steam release hiss (0.95s .. 2.35s)
            double hissEnv = envelope(t, 0.95, 0.18, 0.55, 0.65);
            double whiteL = rng.nextDouble() * 2.0 - 1.0;
            double whiteR = rng.nextDouble() * 2.0 - 1.0;
            lpSteamL += 0.14 * (whiteL - lpSteamL);
            lpSteamR += 0.14 * (whiteR - lpSteamR);
            double hissL = hissEnv * 0.24 * lpSteamL;
            double hissR = hissEnv * 0.24 * lpSteamR;

            // 3. Accelerating rhythmic steam chug-chug (1.2s .. 5.5s)
            double chugEnv = envelope(t, 1.15, 0.35, 3.0, 1.0);
            double moveFrac = Math.clamp((t - 1.15) / 4.2, 0.0, 1.0);
            double chugHz = 1.7 + 2.1 * moveFrac;
            chugPhase += chugHz / SAMPLE_RATE;
            double cycle = chugPhase - Math.floor(chugPhase);
            double pulse = Math.pow(Math.max(0.0, Math.sin(Math.PI * Math.min(1.0, cycle * 2.2))), 2.2);
            double noise = rng.nextDouble() * 2.0 - 1.0;
            lpChug += 0.11 * (noise - lpChug);
            double lowThump = Math.sin(2.0 * Math.PI * 78.0 * t) * Math.exp(-cycle * 9.0);
            double chug = chugEnv * (0.34 * pulse * lpChug + 0.14 * lowThump);

            // Pan train slightly right-to-center as it departs
            double pan = 0.62 - 0.22 * moveFrac; // 0 = left, 1 = right
            double sampleL = whistle * 0.95 + hissL + chug * (1.0 - pan * 0.5);
            double sampleR = whistle * 1.05 + hissR + chug * (0.5 + pan * 0.5);

            // Gentle loop fade-in / fade-out (0.15s)
            double masterFade = Math.min(1.0, t / 0.15) * Math.min(1.0, (durationSec - t) / 0.25);
            left[i] = sampleL * masterFade;
            right[i] = sampleR * masterFade;
        }

        // Subtle warm station hall echo (130ms & 240ms feedback taps)
        applyStationReverb(left, right);

        writeStereoWav(outPath, left, right);
        System.out.printf("Synthesized %.1fs train departure WAV -> %s%n", durationSec, outPath);
    }

    private static double envelope(double t, double start, double attack, double hold, double release) {
        if (t < start) return 0.0;
        double dt = t - start;
        if (dt < attack) return dt / attack;
        if (dt < attack + hold) return 1.0;
        double rel = dt - attack - hold;
        if (rel < release) return 1.0 - (rel / release);
        return 0.0;
    }

    private static void applyStationReverb(double[] left, double[] right) {
        int d1 = (int) (SAMPLE_RATE * 0.13);
        int d2 = (int) (SAMPLE_RATE * 0.24);
        for (int i = d2; i < left.length; i++) {
            left[i] += 0.22 * right[i - d1] + 0.12 * left[i - d2];
            right[i] += 0.22 * left[i - d1] + 0.12 * right[i - d2];
        }
    }

    private static void writeStereoWav(Path path, double[] left, double[] right) throws IOException {
        int numSamples = left.length;
        int dataBytes = numSamples * CHANNELS * 2;
        try (var out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(path.toFile())))) {
            out.writeBytes("RIFF");
            writeIntLE(out, 36 + dataBytes);
            out.writeBytes("WAVE");
            out.writeBytes("fmt ");
            writeIntLE(out, 16);
            writeShortLE(out, 1); // PCM
            writeShortLE(out, CHANNELS);
            writeIntLE(out, SAMPLE_RATE);
            writeIntLE(out, SAMPLE_RATE * CHANNELS * 2);
            writeShortLE(out, CHANNELS * 2);
            writeShortLE(out, 16);
            out.writeBytes("data");
            writeIntLE(out, dataBytes);

            for (int i = 0; i < numSamples; i++) {
                short sL = (short) Math.round(Math.clamp(left[i], -0.95, 0.95) * 32767.0);
                short sR = (short) Math.round(Math.clamp(right[i], -0.95, 0.95) * 32767.0);
                writeShortLE(out, sL);
                writeShortLE(out, sR);
            }
        }
    }

    private static void writeIntLE(DataOutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
        out.write((v >> 16) & 0xFF);
        out.write((v >> 24) & 0xFF);
    }

    private static void writeShortLE(DataOutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }
}
