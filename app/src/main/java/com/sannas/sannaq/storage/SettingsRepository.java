package com.sannas.sannaq.storage;

import android.content.Context;
import android.content.SharedPreferences;

import com.sannas.sannaq.model.AudioSettings;

public final class SettingsRepository {

    private static final String PREFS_NAME = "sanna_eq_settings";

    private static final String KEY_PREAMP = "preamp_gain";
    private static final String KEY_SELECTED_PRESET = "selected_preset";
    private static final String KEY_ENGINE_ENABLED = "engine_enabled";
    private static final String KEY_BAND_PREFIX = "band_gain_";

    private final SharedPreferences preferences;

    public SettingsRepository(Context context) {
        preferences = context.getApplicationContext()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public AudioSettings load() {
        AudioSettings settings = new AudioSettings();

        settings.setPreampGain(
            preferences.getFloat(KEY_PREAMP, 0f)
        );

        settings.setSelectedPreset(
            preferences.getInt(KEY_SELECTED_PRESET, 0)
        );

        settings.setEngineEnabled(
            preferences.getBoolean(KEY_ENGINE_ENABLED, false)
        );

        for (int i = 0; i < AudioSettings.BAND_COUNT; i++) {
            settings.setBandGain(
                i,
                preferences.getFloat(KEY_BAND_PREFIX + i, 0f)
            );
        }

        return settings;
    }

    public void save(AudioSettings settings) {
        if (settings == null) {
            throw new IllegalArgumentException(
                "AudioSettings cannot be null."
            );
        }

        SharedPreferences.Editor editor = preferences.edit();

        editor.putFloat(KEY_PREAMP, settings.getPreampGain());
        editor.putInt(
            KEY_SELECTED_PRESET,
            settings.getSelectedPreset()
        );
        editor.putBoolean(
            KEY_ENGINE_ENABLED,
            settings.isEngineEnabled()
        );

        for (int i = 0; i < AudioSettings.BAND_COUNT; i++) {
            editor.putFloat(
                KEY_BAND_PREFIX + i,
                settings.getBandGain(i)
            );
        }

        editor.apply();
    }

    public void clear() {
        preferences.edit().clear().apply();
    }
}
