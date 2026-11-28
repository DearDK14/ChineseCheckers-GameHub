package client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.prefs.Preferences;

/**
 * Lightweight synthesized Java Sound engine for Chinese Checkers.
 * Produces tactile water-marimba SFX and a warm polyphonic ambient melody
 * ("Coral Breeze") with zero external audio asset dependencies.
 */
public final class SoundEngine {

    private static final float SAMPLE_RATE = 44100f;
    private static final String PREF_SFX_ENABLED = "audio_sfx_enabled";
    private static final String PREF_MUSIC_ENABLED = "audio_music_enabled";
    private static final String PREF_AUDIO_VOLUME = "audio_volume";

    private static final ExecutorService SFX_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "SoundEngine-SFX");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile boolean sfxEnabled = loadBooleanPref(PREF_SFX_ENABLED, true);
    private static volatile boolean musicEnabled = loadBooleanPref(PREF_MUSIC_ENABLED, false);
    private static volatile int volume = clampVolume(loadIntPref(PREF_AUDIO_VOLUME, 80));

    private static final Object AMBIENCE_LOCK = new Object();
    private static Thread ambienceThread;
    private static volatile boolean ambienceRunning;

    static {
        updateAmbienceLoop();
    }

    private SoundEngine() {}

    public static boolean isSfxEnabled() {
        return sfxEnabled;
    }

    public static boolean isMusicEnabled() {
        return musicEnabled;
    }

    public static int getVolume() {
        return volume;
    }

    public static void configure(boolean sfx, boolean music, int vol) {
        sfxEnabled = sfx;
        musicEnabled = music;
        volume = clampVolume(vol);
        savePreferences();
        updateAmbienceLoop();
    }

    public static void playSelect() {
        playNotes(new double[][] {
                {580, 740, 48}
        }, 0.28, false);
    }

    public static void playMove() {
        playNotes(new double[][] {
                {523.25, 659.25, 90}
        }, 0.34, false);
    }

    public static void playJump() {
        playNotes(new double[][] {
                {587.33, 622.25, 65},
                {783.99, 880.00, 95}
        }, 0.36, false);
    }

    public static void playInvalid() {
        playNotes(new double[][] {
                {210, 155, 85}
        }, 0.30, false);
    }

    public static void playChat() {
        playNotes(new double[][] {
                {740.0, 880.0, 70}
        }, 0.25, false);
    }

    public static void playReaction() {
        playNotes(new double[][] {
                {783.99, 1046.50, 75},
                {1174.66, 1318.51, 80}
        }, 0.28, false);
    }

    public static void playInvite() {
        playNotes(new double[][] {
                {587.33, 587.33, 75},
                {880.00, 880.00, 85},
                {1174.66, 1174.66, 130}
        }, 0.34, false);
    }

    public static void playRematch() {
        playNotes(new double[][] {
                {440.00, 523.25, 80},
                {659.25, 880.00, 120}
        }, 0.34, false);
    }

    public static void playTickWarning() {
        playNotes(new double[][] {
                {660.0, 620.0, 38}
        }, 0.16, false);
    }

    public static void playWin() {
        playNotes(new double[][] {
                {523.25, 523.25, 95},
                {659.25, 659.25, 95},
                {783.99, 783.99, 105},
                {1046.50, 1046.50, 220}
        }, 0.40, false);
    }

    public static void playLose() {
        playNotes(new double[][] {
                {392.00, 349.23, 140},
                {293.66, 261.63, 210}
        }, 0.32, false);
    }

    public static void playTestChime(int previewVolume) {
        int clamped = clampVolume(previewVolume);
        playNotesWithVolume(new double[][] {
                {523.25, 523.25, 80},
                {659.25, 659.25, 85},
                {783.99, 1046.50, 150}
        }, 0.38, clamped, true);
    }

    public static void shutdown() {
        synchronized (AMBIENCE_LOCK) {
            ambienceRunning = false;
            if (ambienceThread != null) {
                ambienceThread.interrupt();
                ambienceThread = null;
            }
        }
        SFX_EXECUTOR.shutdownNow();
    }

    private static void playNotes(double[][] notes, double gainScale, boolean force) {
        playNotesWithVolume(notes, gainScale, volume, force);
    }

    private static void playNotesWithVolume(double[][] notes, double gainScale, int volPercent, boolean force) {
        if ((!force && !sfxEnabled) || volPercent <= 0) {
            return;
        }
        double effectiveGain = (volPercent / 100.0) * gainScale;
        if (effectiveGain <= 0.001) {
            return;
        }
        try {
            SFX_EXECUTOR.submit(() -> renderAndPlay(notes, effectiveGain));
        } catch (Exception ignored) {}
    }

    /**
     * Plays a continuous, warm 4-bar chill soundtrack ("Coral Breeze"):
     * Cmaj9 -> Gmaj7/B -> Am9 -> Fmaj7 with soft pad chords, harp arpeggio,
     * and pentatonic melody loop.
     */
    private static void updateAmbienceLoop() {
        synchronized (AMBIENCE_LOCK) {
            boolean shouldRun = musicEnabled && volume > 0;
            if (!shouldRun) {
                ambienceRunning = false;
                if (ambienceThread != null) {
                    ambienceThread.interrupt();
                    ambienceThread = null;
                }
                return;
            }
            if (ambienceThread != null && ambienceThread.isAlive()) {
                return;
            }
            ambienceRunning = true;
            ambienceThread = new Thread(SoundEngine::runMusicStream, "SoundEngine-CoralBreeze");
            ambienceThread.setDaemon(true);
            ambienceThread.start();
        }
    }

    private static void runMusicStream() {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        if (!AudioSystem.isLineSupported(info)) {
            return;
        }

        // 4 bars, each 2.4s (100 BPM quarter=0.6s, 4 beats/bar)
        double[][] padChords = {
                {130.81, 196.00, 246.94, 293.66}, // Cmaj9
                {123.47, 196.00, 246.94, 369.99}, // Gmaj7/B
                {110.00, 164.81, 246.94, 329.63}, // Am9
                { 87.31, 174.61, 220.00, 329.63}  // Fmaj7
        };
        double[][] melodyBars = {
                {523.25, 587.33, 659.25, 783.99, 659.25, 587.33},
                {493.88, 587.33, 739.99, 587.33, 493.88, 392.00},
                {440.00, 523.25, 659.25, 783.99, 659.25, 523.25},
                {349.23, 440.00, 523.25, 659.25, 587.33, 523.25}
        };

        int barSamples = (int) (2.4 * SAMPLE_RATE);
        byte[] buffer = new byte[barSamples * 2];

        try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
            line.open(format, 16384);
            line.start();
            int barIdx = 0;

            while (ambienceRunning && musicEnabled) {
                int vol = volume;
                if (vol <= 0) {
                    Thread.sleep(150);
                    continue;
                }
                double masterGain = (vol / 100.0) * 0.14;
                double[] chord = padChords[barIdx % padChords.length];
                double[] melody = melodyBars[barIdx % melodyBars.length];
                int stepSamples = barSamples / melody.length;

                for (int i = 0; i < barSamples; i++) {
                    if (!ambienceRunning || !musicEnabled) {
                        break;
                    }
                    double tBar = i / SAMPLE_RATE;
                    // Smooth crossfade envelope per bar so chord changes swell softly
                    double barPhase = (double) i / barSamples;
                    double padEnv = Math.sin(Math.PI * Math.min(1.0, barPhase / 0.14)) * 0.45 + 0.55;
                    if (barPhase > 0.88) {
                        padEnv *= (1.0 - barPhase) / 0.12;
                    }

                    double padMix = 0.0;
                    for (int c = 0; c < chord.length; c++) {
                        padMix += Math.sin(2.0 * Math.PI * chord[c] * tBar) * (c == 0 ? 0.42 : 0.22);
                    }

                    int noteIdx = Math.min(melody.length - 1, i / stepSamples);
                    int noteSample = i % stepSamples;
                    double tNote = noteSample / SAMPLE_RATE;
                    double noteFrac = (double) noteSample / stepSamples;
                    double noteAttack = Math.min(1.0, noteSample / (SAMPLE_RATE * 0.014));
                    double noteDecay = Math.exp(-3.1 * noteFrac);
                    double noteFreq = melody[noteIdx];
                    double harpWave = Math.sin(2.0 * Math.PI * noteFreq * tNote)
                            + 0.24 * Math.sin(4.0 * Math.PI * noteFreq * tNote)
                            + 0.08 * Math.sin(6.0 * Math.PI * noteFreq * tNote);
                    double harpMix = harpWave * noteAttack * noteDecay * 0.55;

                    double sample = (padMix * padEnv * 0.45 + harpMix) * masterGain;
                    short pcm = (short) Math.max(-32767, Math.min(32767, sample * 32767.0));
                    buffer[i * 2] = (byte) (pcm & 0xFF);
                    buffer[i * 2 + 1] = (byte) ((pcm >> 8) & 0xFF);
                }

                line.write(buffer, 0, buffer.length);
                barIdx++;
            }
            line.stop();
        } catch (InterruptedException ignored) {
        } catch (Throwable ignored) {}
    }

    private static void renderAndPlay(double[][] notes, double gain) {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        if (!AudioSystem.isLineSupported(info)) {
            return;
        }
        try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
            line.open(format, 4096);
            line.start();

            for (double[] note : notes) {
                double fStart = note[0];
                double fEnd = note[1];
                int ms = (int) Math.max(10, note[2]);
                int samples = (int) ((ms / 1000.0) * SAMPLE_RATE);
                byte[] buffer = new byte[samples * 2];

                double phase = 0.0;
                for (int i = 0; i < samples; i++) {
                    double t = (double) i / samples;
                    double freq = fStart + (fEnd - fStart) * t;
                    phase += 2.0 * Math.PI * freq / SAMPLE_RATE;

                    // Soft bell/water envelope: fast gentle attack, smooth exponential decay
                    double attack = Math.min(1.0, i / (SAMPLE_RATE * 0.008));
                    double decay = Math.exp(-3.4 * t) * (1.0 - Math.pow(t, 4));
                    double env = attack * Math.max(0.0, decay);

                    double wave = Math.sin(phase) + 0.18 * Math.sin(phase * 2.0);
                    double val = wave * env * gain * 0.65;
                    short pcm = (short) Math.max(-32767, Math.min(32767, val * 32767.0));
                    buffer[i * 2] = (byte) (pcm & 0xFF);
                    buffer[i * 2 + 1] = (byte) ((pcm >> 8) & 0xFF);
                }
                line.write(buffer, 0, buffer.length);
            }

            line.drain();
            line.stop();
        } catch (Throwable ignored) {}
    }

    private static int clampVolume(int vol) {
        return Math.max(0, Math.min(100, vol));
    }

    private static boolean loadBooleanPref(String key, boolean fallback) {
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            return prefs.getBoolean(key, fallback);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int loadIntPref(String key, int fallback) {
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            return prefs.getInt(key, fallback);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static void savePreferences() {
        try {
            Preferences prefs = Preferences.userNodeForPackage(ChineseCheckersClient.class);
            prefs.putBoolean(PREF_SFX_ENABLED, sfxEnabled);
            prefs.putBoolean(PREF_MUSIC_ENABLED, musicEnabled);
            prefs.putInt(PREF_AUDIO_VOLUME, volume);
        } catch (Exception ignored) {}
    }
}
