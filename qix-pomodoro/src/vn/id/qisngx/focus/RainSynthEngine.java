/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.focus;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;

/**
 * Zero-asset procedural ambient noise synthesizer (Rain & Deep Brown Noise).
 * Pure PCM 16-bit mono via AudioTrack — zero MP3/WAV files bundled.
 */
public class RainSynthEngine {
    public static final int MODE_OFF = 0;
    public static final int MODE_RAIN = 1;
    public static final int MODE_BROWN = 2;

    private static final int SAMPLE_RATE = 24000;
    private static final int CHUNK_SAMPLES = 2048;

    private volatile int mode = MODE_OFF;
    private volatile boolean running = false;
    private Thread synthThread;

    public int getMode() {
        return mode;
    }

    public synchronized void setMode(int newMode) {
        this.mode = newMode;
        if (newMode == MODE_OFF) {
            stop();
        } else if (!running) {
            start();
        }
    }

    public synchronized void start() {
        if (running || mode == MODE_OFF) return;
        running = true;
        synthThread = new Thread(this::renderLoop, "QixRainSynth");
        synthThread.setDaemon(true);
        synthThread.start();
    }

    public synchronized void stop() {
        running = false;
        Thread t = synthThread;
        synthThread = null;
        if (t != null) {
            t.interrupt();
        }
    }

    private void renderLoop() {
        int minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int bufBytes = Math.max(minBuf, CHUNK_SAMPLES * 2);

        AudioTrack track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build();

        short[] pcm = new short[CHUNK_SAMPLES];
        Random rng = new Random();
        double brown = 0.0;
        double lp = 0.0;
        double droplet = 0.0;
        double gain = 0.0;

        try {
            track.play();
            while (running && mode != MODE_OFF) {
                int curMode = mode;
                for (int i = 0; i < CHUNK_SAMPLES; i++) {
                    // Smooth fade-in to prevent click on start
                    gain += (1.0 - gain) * 0.002;
                    double white = rng.nextDouble() * 2.0 - 1.0;

                    if (curMode == MODE_BROWN) {
                        brown = (brown + 0.03 * white) / 1.03;
                        double sample = brown * 3.1 * gain;
                        pcm[i] = clampPcm(sample);
                    } else {
                        // Rain: soft pink-ish wash + subtle random droplets
                        brown = (brown + 0.045 * white) / 1.045;
                        lp = lp + 0.14 * (white - lp);
                        if (rng.nextInt(1400) == 0) {
                            droplet = (rng.nextDouble() * 0.5 + 0.2);
                        } else {
                            droplet *= 0.992;
                        }
                        double sample = (brown * 2.0 + lp * 0.32 + droplet * white * 0.45) * gain;
                        pcm[i] = clampPcm(sample);
                    }
                }
                track.write(pcm, 0, CHUNK_SAMPLES);
            }
        } catch (IllegalStateException ignored) {
            // AudioTrack released during shutdown
        } finally {
            try {
                track.stop();
            } catch (IllegalStateException ignored) {}
            track.release();
        }
    }

    private short clampPcm(double sample) {
        if (sample > 0.95) sample = 0.95;
        else if (sample < -0.95) sample = -0.95;
        return (short) (sample * Short.MAX_VALUE);
    }
}
