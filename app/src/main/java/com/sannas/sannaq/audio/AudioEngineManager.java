package com.sannas.sannaq.audio;

import android.media.audiofx.DynamicsProcessing;
import android.os.Build;

import com.sannas.sannaq.model.AudioSettings;

public final class AudioEngineManager {

    private static final int BAND_COUNT = 10;

    private static final float[] BAND_FREQUENCIES = {
        31.25f,
        62.5f,
        125f,
        250f,
        500f,
        1000f,
        2000f,
        4000f,
        8000f,
        16000f
    };

    public enum State {
        DISABLED,
        READY,
        ACTIVE,
        UNSUPPORTED,
        ERROR
    }

    private DynamicsProcessing effect;
    private State state = State.DISABLED;
    private String lastError;

    public AudioEngineManager() {
        checkCompatibility();
    }

    public boolean isSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P;
    }

    public State getState() {
        return state;
    }

    public String getLastError() {
        return lastError;
    }

    public boolean isActive() {
        return state == State.ACTIVE;
    }

    public synchronized boolean initialize() {
        if (!isSupported()) {
            state = State.UNSUPPORTED;
            lastError = "DynamicsProcessing requires Android 9 or newer.";
            return false;
        }

        if (effect != null && state == State.ACTIVE) {
            return true;
        }

        release();

        try {
            DynamicsProcessing.Config config = createConfig();

            effect = new DynamicsProcessing(
                0,
                0,
                config
            );

            effect.setEnabled(true);

            if (!effect.getEnabled()) {
                throw new IllegalStateException(
                    "Audio effect could not be enabled."
                );
            }

            state = State.ACTIVE;
            lastError = null;

            return true;

        } catch (Exception e) {
            releaseEffectOnly();

            state = State.ERROR;
            lastError = e.getClass().getSimpleName()
                + ": " + e.getMessage();

            return false;
        }
    }

    public synchronized boolean initialize(AudioSettings settings) {
        if (!initialize()) {
            return false;
        }

        return applySettings(settings);
    }

    private DynamicsProcessing.Config createConfig() {

        DynamicsProcessing.Config.Builder builder =
            new DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                false,
                0,
                false,
                0,
                true,
                BAND_COUNT,
                true
            );

        builder.setPreferredFrameDuration(10f);

        DynamicsProcessing.Eq postEq =
            new DynamicsProcessing.Eq(
                true,
                true,
                BAND_COUNT
            );

        for (int i = 0; i < BAND_COUNT; i++) {
            DynamicsProcessing.EqBand band =
                new DynamicsProcessing.EqBand(
                    true,
                    BAND_FREQUENCIES[i],
                    0f
                );

            postEq.setBand(i, band);
        }

        builder.setPostEqAllChannelsTo(postEq);

        DynamicsProcessing.Limiter limiter =
            new DynamicsProcessing.Limiter(
                true,
                true,
                0,
                1f,
                100f,
                10f,
                -1f,
                0f
            );

        builder.setLimiterAllChannelsTo(limiter);

        return builder.build();
    }

    public synchronized boolean applySettings(AudioSettings settings) {
        if (settings == null || !isActive()) {
            return false;
        }

        if (!setPreampGain(settings.getPreampGain())) {
            return false;
        }

        for (int i = 0; i < BAND_COUNT; i++) {
            if (!setBandGain(i, settings.getBandGain(i))) {
                return false;
            }
        }

        return true;
    }

    public synchronized boolean setPreampGain(float gain) {
        if (!isActive()) {
            return false;
        }

        try {
            float safeGain = clamp(gain, -15f, 15f);

            effect.setInputGainAllChannelsTo(safeGain);

            return true;

        } catch (Exception e) {
            setError(e);
            return false;
        }
    }

    public synchronized boolean setBandGain(int index, float gain) {
        if (!isActive()) {
            return false;
        }

        if (index < 0 || index >= BAND_COUNT) {
            return false;
        }

        try {
            float safeGain = clamp(gain, -15f, 15f);

            DynamicsProcessing.EqBand band =
                new DynamicsProcessing.EqBand(
                    true,
                    BAND_FREQUENCIES[index],
                    safeGain
                );

            effect.setPostEqBandAllChannelsTo(index, band);

            return true;

        } catch (Exception e) {
            setError(e);
            return false;
        }
    }

    public synchronized void release() {
        releaseEffectOnly();

        if (state != State.UNSUPPORTED) {
            state = State.DISABLED;
        }

        lastError = null;
    }

    private void releaseEffectOnly() {
        if (effect != null) {
            try {
                effect.setEnabled(false);
            } catch (Exception ignored) {
            }

            try {
                effect.release();
            } catch (Exception ignored) {
            }

            effect = null;
        }
    }

    private void setError(Exception e) {
        state = State.ERROR;
        lastError = e.getClass().getSimpleName()
            + ": " + e.getMessage();
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private void checkCompatibility() {
        if (!isSupported()) {
            state = State.UNSUPPORTED;
            lastError = "Android version is not supported.";
        }
    }
}
