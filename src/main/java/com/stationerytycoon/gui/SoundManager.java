package com.stationerytycoon.gui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Pure-Java procedural sound synthesizer for Stationery Tycoon.
 * Generates crisp retro/tycoon sound effects with zero external audio files!
 */
public class SoundManager {

    private static boolean muted = false;

    public static boolean isMuted() {
        return muted;
    }

    public static void toggleMute() {
        muted = !muted;
    }

    /** Cash register "Cha-Ching!" when a customer pays. */
    public static void playCash() {
        playSequence(new double[][]{{987.77, 55, 0.25}, {1318.51, 130, 0.30}});
    }

    /** Crisp coin/purchase sound when buying stock or upgrades. */
    public static void playCoin() {
        playSequence(new double[][]{{783.99, 45, 0.22}, {1046.50, 80, 0.25}});
    }

    /** Shop door chime when opening for the day. */
    public static void playOpenBell() {
        playSequence(new double[][]{{659.25, 90, 0.25}, {880.00, 90, 0.25}, {1174.66, 160, 0.28}});
    }

    /** Soft low buzz when a customer leaves unhappy. */
    public static void playNegative() {
        playSequence(new double[][]{{220.00, 75, 0.16}});
    }

    /** Cheerful fanfare on victory or profitable report. */
    public static void playFanfare() {
        playSequence(new double[][]{
                {523.25, 80, 0.25},
                {659.25, 80, 0.25},
                {783.99, 80, 0.25},
                {1046.50, 220, 0.32}
        });
    }

    /** Plays notes asynchronously on a background thread so UI never freezes. */
    private static void playSequence(double[][] notes) {
        if (muted) return;
        Thread t = new Thread(() -> {
            float sampleRate = 22050f;
            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format);
                line.start();
                for (double[] note : notes) {
                    double freq = note[0];
                    int ms = (int) note[1];
                    double vol = note[2];
                    int samples = (int) ((ms / 1000.0) * sampleRate);
                    byte[] buf = new byte[samples];
                    for (int i = 0; i < samples; i++) {
                        double env = 1.0 - ((double) i / samples); // smooth fade-out
                        double angle = (2.0 * Math.PI * i * freq) / sampleRate;
                        buf[i] = (byte) (Math.sin(angle) * 127.0 * vol * env);
                    }
                    line.write(buf, 0, buf.length);
                }
                line.drain();
            } catch (Exception ignored) {
                // Gracefully ignore if system has no audio device
            }
        }, "TycoonAudio");
        t.setDaemon(true);
        t.start();
    }
}