package com.sannas.sannaq;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.SeekBar;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;

import java.util.Locale;

import com.sannas.sannaq.model.AudioSettings;
import com.sannas.sannaq.storage.SettingsRepository;
import com.sannas.sannaq.audio.AudioEngineManager;

public class MainActivity extends Activity {

    private FrameLayout pageContainer;
    private TextView[] navigationItems;

    private SettingsRepository settingsRepository;
    private AudioSettings audioSettings;
    private AudioEngineManager audioEngineManager;

    private int selectedPage = 0;

    private final int[] navigationIds = {
        R.id.navDashboard,
        R.id.navEqualizer,
        R.id.navPresets,
        R.id.navSettings
    };

    private final String[] pageNames = {
        "Dashboard", "Equalizer", "Presets", "Settings"
    };

    private final String[] frequencies = {
        "31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz",
        "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz"
    };

    private final String[] presetNames = {
        "Flat", "Bass Boost", "Treble Boost",
        "Vocal", "Rock", "Pop", "Classical"
    };

    private final String[] presetDescriptions = {
        "Neutral frequency response",
        "Deep and powerful low frequencies",
        "Brighter and more detailed highs",
        "Clearer vocals and dialogue",
        "Energetic and punchy sound",
        "Balanced and lively listening",
        "Smooth and natural sound"
    };

    private final float[][] presets = {
        {0,0,0,0,0,0,0,0,0,0},
        {3,4,4,2,0,0,0,0,0,0},
        {0,0,0,0,0,0,1,3,4,3},
        {-2,-1,0,2,3,2,1,0,-1,-2},
        {3,3,1,-1,-2,1,3,3,2,2},
        {-1,2,3,2,0,1,2,2,1,0},
        {3,2,1,0,-1,-1,0,1,2,3}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        settingsRepository = new SettingsRepository(this);
        audioSettings = settingsRepository.load();
        audioEngineManager = new AudioEngineManager();

        pageContainer = findViewById(R.id.pageContainer);
        navigationItems = new TextView[4];

        for (int i = 0; i < navigationIds.length; i++) {
            final int index = i;
            navigationItems[i] = findViewById(navigationIds[i]);
            navigationItems[i].setOnClickListener(
                v -> showPage(index)
            );
        }

        showPage(0);
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (audioSettings != null
                && audioSettings.isEngineEnabled()
                && audioEngineManager != null) {
            audioEngineManager.initialize();
        }
    }

    @Override
    protected void onStop() {
        if (audioEngineManager != null) {
            audioEngineManager.release();
        }

        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (audioEngineManager != null) {
            audioEngineManager.release();
            audioEngineManager = null;
        }

        super.onDestroy();
    }

    private void showPage(int position) {
        selectedPage = position;
        pageContainer.removeAllViews();

        if (position == 0) {
            View dashboard = getLayoutInflater().inflate(
                R.layout.page_dashboard,
                pageContainer,
                false
            );

            dashboard.findViewById(R.id.dashboardEngineButton)
                .setOnClickListener(v -> showPage(3));

            dashboard.findViewById(R.id.dashboardPresetButton)
                .setOnClickListener(v -> showPage(2));

            dashboard.findViewById(R.id.dashboardEqualizerButton)
                .setOnClickListener(v -> showPage(1));

            TextView presetName =
                dashboard.findViewById(R.id.dashboardPresetName);

            presetName.setText(getCurrentPresetName());

            pageContainer.addView(dashboard);

        } else if (position == 1) {
            View equalizer = getLayoutInflater().inflate(
                R.layout.page_equalizer,
                pageContainer,
                false
            );

            setupEqualizer(equalizer);
            pageContainer.addView(equalizer);

        } else if (position == 2) {
            View presetsPage = getLayoutInflater().inflate(
                R.layout.page_presets,
                pageContainer,
                false
            );

            setupPresets(presetsPage);
            pageContainer.addView(presetsPage);

        } else if (position == 3) {
            View settingsPage = getLayoutInflater().inflate(
                R.layout.page_settings,
                pageContainer,
                false
            );

            pageContainer.addView(settingsPage);

        } else {
            showPlaceholder(position);
        }

        updateNavigation();
    }

    private void setupEqualizer(View page) {
        LinearLayout container = page.findViewById(
            R.id.eqBandsContainer
        );

        SeekBar preamp = page.findViewById(
            R.id.preampSeekBar
        );

        TextView preampValue = page.findViewById(
            R.id.preampValue
        );

        preamp.setProgress(Math.round(
            audioSettings.getPreampGain() * 10f + 150f
        ));

        updateGainLabel(
            preampValue,
            audioSettings.getPreampGain()
        );

        preamp.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(
                    SeekBar bar,
                    int progress,
                    boolean fromUser
                ) {
                    audioSettings.setPreampGain(
                        (progress - 150) / 10f
                    );

                    updateGainLabel(
                        preampValue,
                        audioSettings.getPreampGain()
                    );

                    if (fromUser) {
                        saveSettings();
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar bar) {}

                @Override
                public void onStopTrackingTouch(SeekBar bar) {}
            }
        );

        for (int i = 0; i < AudioSettings.BAND_COUNT; i++) {
            addBandRow(container, i);
        }

        page.findViewById(R.id.resetEqButton)
            .setOnClickListener(v -> {
                audioSettings.reset();
                saveSettings();
                showPage(1);
            });
    }

    private void addBandRow(
        LinearLayout container,
        int index
    ) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.setBackgroundResource(R.drawable.bg_dashboard_card);

        LinearLayout.LayoutParams cardParams =
            new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(9);
        card.setLayoutParams(cardParams);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);

        TextView frequency = new TextView(this);
        frequency.setText(frequencies[index]);
        frequency.setTextColor(getColor(R.color.text_primary));
        frequency.setTextSize(14);
        frequency.setTypeface(null, Typeface.BOLD);

        TextView value = new TextView(this);
        value.setTextColor(getColor(R.color.pineapple));
        value.setTextSize(12);
        value.setTypeface(null, Typeface.BOLD);

        heading.addView(
            frequency,
            new LinearLayout.LayoutParams(0, -2, 1)
        );

        heading.addView(value);

        SeekBar slider = new SeekBar(this);
        slider.setMax(300);

        slider.setProgress(Math.round(
            audioSettings.getBandGain(index) * 10f + 150f
        ));

        slider.setProgressTintList(
            ColorStateList.valueOf(getColor(R.color.pineapple))
        );

        slider.setThumbTintList(
            ColorStateList.valueOf(getColor(R.color.pineapple))
        );

        slider.setProgressBackgroundTintList(
            ColorStateList.valueOf(getColor(R.color.text_muted))
        );

        updateGainLabel(value, audioSettings.getBandGain(index));

        slider.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(
                    SeekBar bar,
                    int progress,
                    boolean fromUser
                ) {
                    audioSettings.setBandGain(
                        index,
                        (progress - 150) / 10f
                    );

                    if (fromUser) {
                        audioSettings.setSelectedPreset(-1);
                        saveSettings();
                    }

                    updateGainLabel(
                        value,
                        audioSettings.getBandGain(index)
                    );
                }

                @Override
                public void onStartTrackingTouch(SeekBar bar) {}

                @Override
                public void onStopTrackingTouch(SeekBar bar) {}
            }
        );

        card.addView(heading);
        card.addView(slider);
        container.addView(card);
    }

    private void setupPresets(View page) {
        LinearLayout list = page.findViewById(R.id.presetList);
        TextView selectedLabel = page.findViewById(
            R.id.selectedPresetLabel
        );

        selectedLabel.setText(
            "CURRENTLY SELECTED: "
                + getCurrentPresetName().toUpperCase(Locale.US)
        );

        for (int i = 0; i < presetNames.length; i++) {
            final int index = i;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(16), dp(18), dp(16));
            card.setBackgroundResource(R.drawable.bg_dashboard_card);

            LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

            params.bottomMargin = dp(10);
            card.setLayoutParams(params);

            TextView name = new TextView(this);
            name.setText(presetNames[i]);
            name.setTextSize(17);
            name.setTextColor(getColor(
                audioSettings.getSelectedPreset() == i
                    ? R.color.pineapple
                    : R.color.text_primary
            ));
            name.setTypeface(null, Typeface.BOLD);

            TextView description = new TextView(this);
            description.setText(presetDescriptions[i]);
            description.setTextSize(12);
            description.setTextColor(getColor(R.color.text_secondary));
            description.setPadding(0, dp(5), 0, 0);

            TextView action = new TextView(this);
            action.setText(
                audioSettings.getSelectedPreset() == i
                    ? "SELECTED ✓"
                    : "APPLY PRESET →"
            );
            action.setTextColor(getColor(R.color.pineapple));
            action.setTextSize(10);
            action.setTypeface(null, Typeface.BOLD);
            action.setPadding(0, dp(12), 0, 0);

            card.addView(name);
            card.addView(description);
            card.addView(action);

            card.setClickable(true);
            card.setFocusable(true);

            card.setOnClickListener(v -> {
                applyPreset(index);
                showPage(2);
            });

            list.addView(card);
        }
    }

    private void applyPreset(int index) {
        if (index < 0 || index >= presets.length) {
            return;
        }

        audioSettings.setSelectedPreset(index);
        audioSettings.setBandGains(presets[index]);
        saveSettings();
    }

    private void saveSettings() {
        settingsRepository.save(audioSettings);
    }

    private String getCurrentPresetName() {
        int selectedPreset = audioSettings.getSelectedPreset();

        return selectedPreset >= 0
                && selectedPreset < presetNames.length
            ? presetNames[selectedPreset]
            : "Custom";
    }

    private void updateGainLabel(TextView label, float gain) {
        label.setText(
            String.format(Locale.US, "%+.1f dB", gain)
        );
    }

    private void showPlaceholder(int position) {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(32), dp(24), dp(24));

        TextView brand = new TextView(this);
        brand.setText("S A N N A S");
        brand.setTextColor(getColor(R.color.leaf));
        brand.setTextSize(12);
        brand.setLetterSpacing(0.15f);

        TextView title = new TextView(this);
        title.setText(pageNames[position]);
        title.setTextColor(getColor(R.color.text_primary));
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);

        TextView description = new TextView(this);
        description.setText(pageNames[position] + " is coming soon.");
        description.setTextColor(getColor(R.color.text_secondary));
        description.setTextSize(14);

        page.addView(brand);
        addSpace(page, 12);
        page.addView(title);
        addSpace(page, 8);
        page.addView(description);

        pageContainer.addView(page);
    }

    private void updateNavigation() {
        for (int i = 0; i < navigationItems.length; i++) {
            navigationItems[i].setTextColor(
                getColor(
                    i == selectedPage
                        ? R.color.pineapple
                        : R.color.text_secondary
                )
            );
        }
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);
        parent.addView(
            space,
            new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private int dp(int value) {
        return (int) (
            value * getResources().getDisplayMetrics().density + 0.5f
        );
    }
}
