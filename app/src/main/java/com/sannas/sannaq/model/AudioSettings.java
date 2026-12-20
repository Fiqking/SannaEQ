package com.sannas.sannaq.model;

import java.util.Arrays;

public final class AudioSettings {

    public static final int BAND_COUNT = 10;
    public static final float MIN_GAIN = -15f;
    public static final float MAX_GAIN = 15f;

    private float preampGain;
    private float[] bandGains;
    private int selectedPreset;
    private boolean engineEnabled;

    public AudioSettings() {
        preampGain = 0f;
        bandGains = new float[BAND_COUNT];
        selectedPreset = 0;
        engineEnabled = false;
    }

    public float getPreampGain() {
        return preampGain;
    }

    public void setPreampGain(float gain) {
        preampGain = clamp(gain);
    }

    public float[] getBandGains() {
        return Arrays.copyOf(bandGains, bandGains.length);
    }

    public float getBandGain(int index) {
        checkBandIndex(index);
        return bandGains[index];
    }

    public void setBandGain(int index, float gain) {
        checkBandIndex(index);
        bandGains[index] = clamp(gain);
    }

    public void setBandGains(float[] gains) {
        if (gains == null || gains.length != BAND_COUNT) {
            throw new IllegalArgumentException(
                "Exactly 10 band gains are required."
            );
        }

        for (int i = 0; i < BAND_COUNT; i++) {
            bandGains[i] = clamp(gains[i]);
        }
    }

    public int getSelectedPreset() {
        return selectedPreset;
    }

    public void setSelectedPreset(int preset) {
        if (preset < -1) {
            throw new IllegalArgumentException(
                "Preset index cannot be lower than -1."
            );
        }

        selectedPreset = preset;
    }

    public boolean isEngineEnabled() {
        return engineEnabled;
    }

    public void setEngineEnabled(boolean enabled) {
        engineEnabled = enabled;
    }

    public void reset() {
        preampGain = 0f;
        Arrays.fill(bandGains, 0f);
        selectedPreset = 0;
    }

    private float clamp(float value) {
        return Math.max(MIN_GAIN, Math.min(MAX_GAIN, value));
    }

    private void checkBandIndex(int index) {
        if (index < 0 || index >= BAND_COUNT) {
            throw new IndexOutOfBoundsException(
                "Invalid EQ band index: " + index
            );
        }
    }
}
