package chesscalc;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;

/**
 * Generates and plays ChessCalc's sound effects.
 *
 * <p>All sounds are synthesized in code (no audio files) and pre-generated
 * once at start-up. Playback uses {@link Clip}, whose {@code start()} returns
 * immediately, so the GUI is never blocked. If the audio system cannot be
 * initialised, {@link #isAvailable()} is false and every {@link #play(Sound)}
 * call quietly does nothing.
 */
public final class ChessSound implements AutoCloseable {

    /** The sound effects used by the application. */
    public enum Sound {
        /** Soft wooden tap for ordinary buttons and keys. */
        CLICK,
        /** Two-note chime for a successful equals. */
        EQUALS,
        /** Low descending buzz for rejected input and errors. */
        ERROR
    }

    private static final float SAMPLE_RATE = 44_100f;

    private final Map<Sound, Clip> clips = new EnumMap<>(Sound.class);
    private final boolean available;
    private volatile boolean enabled = true;

    /** Creates the sound system and pre-loads all sounds. Never throws. */
    public ChessSound() {
        boolean ok;
        try {
            clips.put(Sound.CLICK, createClip(buildClick()));
            clips.put(Sound.EQUALS, createClip(buildEquals()));
            clips.put(Sound.ERROR, createClip(buildError()));
            ok = true;
        } catch (LineUnavailableException | RuntimeException ex) {
            // Includes IllegalArgumentException, SecurityException and
            // IllegalStateException thrown by the audio system.
            System.err.println("Sound disabled: " + ex.getMessage());
            close();
            ok = false;
        }
        available = ok;
    }

    /** @return true if the audio system was initialised successfully */
    public boolean isAvailable() {
        return available;
    }

    /** @return true if sound effects are currently switched on */
    public boolean isEnabled() {
        return enabled;
    }

    /** Switches sound effects on or off. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** Plays a sound without blocking. Does nothing if disabled or unavailable. */
    public void play(Sound sound) {
        if (!available || !enabled) {
            return;
        }
        Clip clip = clips.get(sound);
        if (clip == null) {
            return;
        }
        try {
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
            clip.start();
        } catch (RuntimeException ex) {
            // A failed sound must never disturb the calculator.
        }
    }

    /** Releases all audio resources. */
    @Override
    public void close() {
        for (Clip clip : clips.values()) {
            try {
                clip.stop();
                clip.close();
            } catch (RuntimeException ex) {
                // Ignore: we are shutting down anyway.
            }
        }
        clips.clear();
    }

    // ------------------------------------------------------------------
    // Sound design
    // ------------------------------------------------------------------

    private static short[] buildClick() {
        return tone(300, 110, 60, 0.30, 0.30, 6.0);
    }

    private static short[] buildEquals() {
        return concat(
                tone(587, 587, 90, 0.28, 0.0, 4.5),
                tone(880, 880, 230, 0.28, 0.0, 4.0));
    }

    private static short[] buildError() {
        return concat(
                tone(240, 170, 120, 0.30, 0.08, 2.5),
                new short[(int) (SAMPLE_RATE * 0.03)],
                tone(190, 130, 200, 0.30, 0.08, 3.0));
    }

    /**
     * Synthesizes one tone with an exponential decay.
     *
     * @param startHz   frequency at the beginning
     * @param endHz     frequency at the end (a glide)
     * @param millis    duration in milliseconds
     * @param volume    peak volume, 0..1
     * @param noise     amount of noise mixed in, 0..1 (gives a "wooden" tap)
     * @param decayRate how quickly the sound fades (higher means shorter)
     */
    private static short[] tone(double startHz, double endHz, int millis,
                                double volume, double noise, double decayRate) {
        int count = (int) (SAMPLE_RATE * millis / 1000.0);
        short[] samples = new short[count];
        Random random = new Random(42);
        double phase = 0;
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double frequency = startHz + (endHz - startHz) * t;
            phase += 2 * Math.PI * frequency / SAMPLE_RATE;
            double envelope = Math.exp(-decayRate * t);
            double fadeIn = Math.min(1.0, i / (SAMPLE_RATE * 0.002));
            double fadeOut = Math.min(1.0, (count - i) / (SAMPLE_RATE * 0.003));
            double wave = Math.sin(phase) * (1 - noise)
                    + (random.nextDouble() * 2 - 1) * noise;
            samples[i] = (short) (wave * envelope * fadeIn * fadeOut * volume * Short.MAX_VALUE);
        }
        return samples;
    }

    private static short[] concat(short[]... parts) {
        int total = 0;
        for (short[] part : parts) {
            total += part.length;
        }
        short[] result = new short[total];
        int position = 0;
        for (short[] part : parts) {
            System.arraycopy(part, 0, result, position, part.length);
            position += part.length;
        }
        return result;
    }

    private static Clip createClip(short[] samples) throws LineUnavailableException {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        byte[] data = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            data[2 * i] = (byte) (samples[i] & 0xFF);
            data[2 * i + 1] = (byte) ((samples[i] >> 8) & 0xFF);
        }
        Clip clip = AudioSystem.getClip();
        clip.open(format, data, 0, data.length);
        return clip;
    }
}